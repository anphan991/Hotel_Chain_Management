package com.hotel.chain.service.impl;

import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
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
        try {
            Context context = new Context();
            context.setVariables(variables);
            String html = templateEngine.process(templateName, context);

            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, false, "UTF-8");
            helper.setFrom(fromAddress, "UTEHotel Collection");
            helper.setTo(toEmail);
            helper.setSubject(subject);
            helper.setText(html, true);
            mailSender.send(message);

            log.info("UC31 - Đã gửi email '{}' tới {}", subject, toEmail);
        } catch (Exception ex) {
            log.error("UC31 - Gửi email '{}' tới {} thất bại: {}", subject, toEmail, ex.getMessage(), ex);
        }
    }
}
