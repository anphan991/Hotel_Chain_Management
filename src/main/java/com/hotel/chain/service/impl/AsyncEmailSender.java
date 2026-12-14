package com.hotel.chain.service.impl;

import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.util.HtmlUtils;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * UC31 - Tầng chuyển phát bất đồng bộ.
 *
 * <p>Chạy trên luồng nền ({@code mailTaskExecutor}): nạp mẫu Thymeleaf, dựng MIME multipart/alternative
 * (gồm cả bản {@code text/plain} lẫn {@code text/html}) cùng header {@code Reply-To} đồng bộ miền gửi
 * và gửi qua SMTP. Mọi sự cố (email sai, SMTP lỗi kết nối...) chỉ được ghi nhật ký và không được
 * phép lan ra giao dịch nghiệp vụ chính.</p>
 */
@Slf4j
@Component
public class AsyncEmailSender {

    private static final String DEFAULT_SENDER_ADDRESS = "no-reply@utehotel.vn";
    private static final String DEFAULT_SENDER_NAME = "UTEHotel Collection";
    private static final Locale DEFAULT_LOCALE = Locale.forLanguageTag("vi");

    private static final Pattern HEAD_PATTERN = Pattern.compile("(?is)<head\\b[^>]*>.*?</head>");
    private static final Pattern STYLE_SCRIPT_PATTERN = Pattern.compile("(?is)<(style|script)\\b[^>]*>.*?</\\1>");
    private static final Pattern LINK_PATTERN = Pattern.compile("(?is)<a\\b[^>]*href\\s*=\\s*[\"']([^\"']+)[\"'][^>]*>(.*?)</a>");
    private static final Pattern CELL_SEPARATOR_PATTERN = Pattern.compile("(?i)</(?:td|th)>");
    private static final Pattern LINE_BREAK_PATTERN = Pattern.compile("(?i)<(?:br\\s*/?|/p|/div|/tr|/li|/h[1-6]|/table)>");
    private static final Pattern TAG_PATTERN = Pattern.compile("<[^>]+>");
    private static final Pattern HORIZONTAL_SPACE_PATTERN = Pattern.compile("[ \\t\\u00A0\\x0B\\f\\r]+");

    private final JavaMailSender mailSender;
    private final SpringTemplateEngine templateEngine;
    private final String fromAddress;

    public AsyncEmailSender(
        JavaMailSender mailSender,
        SpringTemplateEngine templateEngine,
        @Value("${app.mail.from:" + DEFAULT_SENDER_ADDRESS + "}") String fromAddress
    ) {
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
        this.fromAddress = StringUtils.hasText(fromAddress) ? fromAddress.trim() : DEFAULT_SENDER_ADDRESS;
    }

    @Async("mailTaskExecutor")
    public void send(String toEmail, String subject, String templateName, Map<String, Object> variables) {
        send(toEmail, subject, templateName, variables, null, DEFAULT_LOCALE);
    }

    @Async("mailTaskExecutor")
    public void send(
        String toEmail,
        String subject,
        String templateName,
        Map<String, Object> variables,
        Locale locale
    ) {
        send(toEmail, subject, templateName, variables, null, locale);
    }

    @Async("mailTaskExecutor")
    public void send(
        String toEmail,
        String subject,
        String templateName,
        Map<String, Object> variables,
        Map<String, byte[]> inlinePngImages
    ) {
        send(toEmail, subject, templateName, variables, inlinePngImages, DEFAULT_LOCALE);
    }

    @Async("mailTaskExecutor")
    public void send(
        String toEmail,
        String subject,
        String templateName,
        Map<String, Object> variables,
        Map<String, byte[]> inlinePngImages,
        Locale locale
    ) {
        if (!StringUtils.hasText(toEmail)) {
            log.warn("UC31 - Bỏ qua gửi email '{}' do thiếu địa chỉ người nhận.", subject);
            return;
        }
        try {
            MimeMessage message = buildMimeMessage(toEmail, subject, templateName, variables, inlinePngImages, locale);
            mailSender.send(message);

            log.info("UC31 - Đã gửi email '{}' tới {}", subject, toEmail);
        } catch (Exception ex) {
            log.error("UC31 - Gửi email '{}' tới {} thất bại: {}", subject, toEmail, ex.getMessage(), ex);
        }
    }

    /**
     * Dựng thông điệp MIME {@code multipart/alternative} (plain-text + HTML) và ảnh inline PNG nếu có.
     */
    public MimeMessage buildMimeMessage(
        String toEmail,
        String subject,
        String templateName,
        Map<String, Object> variables,
        Map<String, byte[]> inlinePngImages
    ) throws Exception {
        return buildMimeMessage(toEmail, subject, templateName, variables, inlinePngImages, DEFAULT_LOCALE);
    }

    public MimeMessage buildMimeMessage(
        String toEmail,
        String subject,
        String templateName,
        Map<String, Object> variables,
        Map<String, byte[]> inlinePngImages,
        Locale locale
    ) throws Exception {
        Map<String, Object> templateModel = new HashMap<>();
        if (variables != null) {
            templateModel.putAll(variables);
        }
        if (!StringUtils.hasText(Objects.toString(templateModel.get("supportEmail"), null))) {
            templateModel.put("supportEmail", fromAddress);
        }

        Locale effectiveLocale = locale != null ? locale : DEFAULT_LOCALE;
        Context context = new Context(effectiveLocale);
        context.setVariables(templateModel);
        String html = templateEngine.process(templateName, context);
        String plainText = htmlToPlainText(html);

        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(
            message,
            MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED,
            "UTF-8"
        );
        helper.setFrom(fromAddress, DEFAULT_SENDER_NAME);
        helper.setReplyTo(fromAddress, DEFAULT_SENDER_NAME);
        helper.setTo(toEmail.trim());
        helper.setSubject(subject);
        helper.setText(plainText, html);

        if (inlinePngImages != null && !inlinePngImages.isEmpty()) {
            for (Map.Entry<String, byte[]> entry : inlinePngImages.entrySet()) {
                if (StringUtils.hasText(entry.getKey()) && entry.getValue() != null && entry.getValue().length > 0) {
                    helper.addInline(entry.getKey(), new ByteArrayResource(entry.getValue()), "image/png");
                }
            }
        }
        return message;
    }

    static String htmlToPlainText(String html) {
        if (!StringUtils.hasText(html)) {
            return "";
        }
        String cleaned = HEAD_PATTERN.matcher(html).replaceAll("");
        cleaned = STYLE_SCRIPT_PATTERN.matcher(cleaned).replaceAll("");

        Matcher linkMatcher = LINK_PATTERN.matcher(cleaned);
        StringBuilder withLinks = new StringBuilder();
        while (linkMatcher.find()) {
            String href = HtmlUtils.htmlUnescape(linkMatcher.group(1)).trim();
            String label = HtmlUtils.htmlUnescape(TAG_PATTERN.matcher(linkMatcher.group(2)).replaceAll(""))
                .replace('\r', ' ')
                .replace('\n', ' ')
                .trim();
            String replacement = (!StringUtils.hasText(label) || label.equals(href))
                ? href
                : label + " (" + href + ")";
            linkMatcher.appendReplacement(withLinks, Matcher.quoteReplacement(replacement));
        }
        linkMatcher.appendTail(withLinks);

        String withSeparators = CELL_SEPARATOR_PATTERN.matcher(withLinks.toString()).replaceAll(" ");
        withSeparators = LINE_BREAK_PATTERN.matcher(withSeparators).replaceAll("\n");
        String stripped = HtmlUtils.htmlUnescape(TAG_PATTERN.matcher(withSeparators).replaceAll(""));

        StringBuilder normalized = new StringBuilder();
        boolean previousBlank = false;
        for (String rawLine : stripped.split("\\n")) {
            String line = HORIZONTAL_SPACE_PATTERN.matcher(rawLine).replaceAll(" ").trim();
            if (line.isEmpty()) {
                if (normalized.length() > 0 && !previousBlank) {
                    normalized.append('\n');
                    previousBlank = true;
                }
                continue;
            }
            normalized.append(line).append('\n');
            previousBlank = false;
        }
        return normalized.toString().trim();
    }
}
