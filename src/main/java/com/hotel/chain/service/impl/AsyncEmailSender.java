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
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.util.Map;

/**
 * UC31 - Tầng chuyển phát bất đồng bộ.
 *
 * <p>Chạy trên luồng nền ({@code mailTaskExecutor}): nạp mẫu Thymeleaf, dựng MIME HTML và gửi
 * qua SMTP. Mọi sự cố (email sai, SMTP lỗi kết nối...) chỉ được ghi nhật ký và không được
 * phép lan ra giao dịch nghiệp vụ chính.</p>
 */
@Slf4j
@Component
public class AsyncEmailSender {

    private final JavaMailSender mailSender;
    private final SpringTemplateEngine templateEngine;
    private final String fromAddress;

    public AsyncEmailSender(
        JavaMailSender mailSender,
        SpringTemplateEngine templateEngine,
        @Value("${app.mail.from:no-reply@utehotel.vn}") String fromAddress
    ) {
        this.mailSender = mailSender;
        this.templateEngine = templateEngine;
        this.fromAddress = fromAddress;
    }

    @Async("mailTaskExecutor")
    public void send(String toEmail, String subject, String templateName, Map<String, Object> variables) {
        send(toEmail, subject, templateName, variables, null);
    }

    @Async("mailTaskExecutor")
    public void send(
        String toEmail,
        String subject,
        String templateName,
        Map<String, Object> variables,
        Map<String, byte[]> inlinePngImages
    ) {
        if (!StringUtils.hasText(toEmail)) {
            log.warn("UC31 - Bỏ qua gửi email '{}' do thiếu địa chỉ người nhận.", subject);
            return;
        }
        try {
            Context context = new Context();
            if (variables != null) {
                context.setVariables(variables);
            }
            String html = templateEngine.process(templateName, context);

            boolean hasInlineImages = inlinePngImages != null && !inlinePngImages.isEmpty();
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(
                message,
                hasInlineImages ? MimeMessageHelper.MULTIPART_MODE_MIXED_RELATED : MimeMessageHelper.MULTIPART_MODE_NO,
                "UTF-8"
            );
            helper.setFrom(fromAddress, "UTEHotel Collection");
            helper.setTo(toEmail.trim());
            helper.setSubject(subject);
            helper.setText(html, true);

            if (hasInlineImages) {
                for (Map.Entry<String, byte[]> entry : inlinePngImages.entrySet()) {
                    if (StringUtils.hasText(entry.getKey()) && entry.getValue() != null && entry.getValue().length > 0) {
                        helper.addInline(entry.getKey(), new ByteArrayResource(entry.getValue()), "image/png");
                    }
                }
            }
            mailSender.send(message);

            log.info("UC31 - Đã gửi email '{}' tới {}", subject, toEmail);
        } catch (Exception ex) {
            log.error("UC31 - Gửi email '{}' tới {} thất bại: {}", subject, toEmail, ex.getMessage(), ex);
        }
    }
}
