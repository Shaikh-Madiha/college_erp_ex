package in.college.erp.modules.auth.service;

import in.college.erp.modules.auth.entity.User;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.util.HtmlUtils;

import java.nio.charset.StandardCharsets;

@Service
@RequiredArgsConstructor
@Slf4j
public class PasswordResetEmailService {

    private final ObjectProvider<JavaMailSender> mailSenderProvider;
    private final Environment environment;

    @Value("${app.mail.enabled:false}")
    private boolean mailEnabled;

    @Value("${spring.mail.host:}")
    private String mailHost;

    @Value("${app.mail.from:noreply@college.erp}")
    private String fromAddress;

    @Value("${app.frontend-url:http://localhost:3000}")
    private String frontendUrl;

    public void sendPasswordResetEmail(User user, String rawToken) {
        String baseUrl = frontendUrl.replaceAll("/+$", "");
        String resetLink = baseUrl + "/reset-password?token=" + rawToken;
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();

        if (!mailEnabled || mailSender == null || !StringUtils.hasText(mailHost)) {
            if (!environment.acceptsProfiles(Profiles.of("prod"))) {
                log.info("SMTP email is disabled (set MAIL_ENABLED=true and MAIL_HOST to send email). "
                                + "Password reset link for user {} (expires in 30m): {}",
                        user.getUsername(), resetLink);
            } else {
                log.warn("Password reset email could not be sent for user {} because SMTP is not configured "
                        + "(set MAIL_ENABLED=true and MAIL_HOST).", user.getUsername());
            }
            return;
        }

        String displayName = StringUtils.hasText(user.getFirstName())
                ? user.getFirstName().trim()
                : user.getUsername();

        String plainText = """
                Hello %s,

                We received a request to reset your CodeX College ERP password.

                Reset your password using this link (expires in 30 minutes):
                %s

                Or enter this reset token manually on the reset password page:
                %s

                If you did not request this password reset, you can safely ignore this email.
                """.formatted(displayName, resetLink, rawToken);

        String html = buildHtmlEmail(
                HtmlUtils.htmlEscape(displayName),
                HtmlUtils.htmlEscape(resetLink),
                HtmlUtils.htmlEscape(rawToken)
        );

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(fromAddress);
            helper.setTo(user.getEmail());
            helper.setSubject("Reset your CodeX College ERP password");
            helper.setText(plainText, html);
            mailSender.send(message);
            log.info("Password reset email sent to user {}", user.getUsername());
        } catch (Exception ex) {
            log.error("Failed to send password reset email for user {}: {}", user.getUsername(), ex.getMessage());
        }
    }

    public void sendWelcomeEmail(User user, String enrolmentNo) {
        String baseUrl = frontendUrl.replaceAll("/+$", "");
        String loginLink = baseUrl + "/login";
        JavaMailSender mailSender = mailSenderProvider.getIfAvailable();

        if (!mailEnabled || mailSender == null || !StringUtils.hasText(mailHost)) {
            if (!environment.acceptsProfiles(Profiles.of("prod"))) {
                log.info("SMTP email is disabled (set MAIL_ENABLED=true and MAIL_HOST to send email). "
                                + "Welcome email skipped for user {} ({})",
                        user.getUsername(), user.getEmail());
            } else {
                log.warn("Welcome email could not be sent for user {} because SMTP is not configured "
                        + "(set MAIL_ENABLED=true and MAIL_HOST).", user.getUsername());
            }
            return;
        }

        String displayName = StringUtils.hasText(user.getFirstName())
                ? user.getFirstName().trim()
                : user.getUsername();

        String safeEnrolment = StringUtils.hasText(enrolmentNo) ? enrolmentNo.trim() : "Assigned";
        String plainText = """
                Hello %s,

                Welcome to CodeX College ERP! Your student account has been created successfully.

                Username: %s
                Enrolment Number: %s

                Sign in to access your dashboard, attendance, syllabus, assignments, and results:
                %s

                Regards,
                CodeX College ERP
                """.formatted(displayName, user.getUsername(), safeEnrolment, loginLink);

        String html = """
                <!DOCTYPE html>
                <html lang="en">
                <body style="margin:0;padding:24px;background-color:#F4F7FC;font-family:'Segoe UI',Arial,sans-serif;color:#0F172A;">
                  <div style="max-width:520px;margin:0 auto;background:#FFFFFF;border:1px solid #E2E8F0;border-radius:14px;padding:32px;">
                    <h2 style="margin:0 0 12px;font-size:20px;color:#0F172A;">Welcome to CodeX College ERP!</h2>
                    <p style="margin:0 0 16px;font-size:14px;line-height:1.6;color:#334155;">
                      Hello %s, your student account has been created successfully.
                    </p>
                    <div style="padding:14px 16px;border-radius:8px;background:#F1F5F9;border:1px solid #CBD5E1;font-size:13px;line-height:1.7;color:#0F172A;">
                      <div><strong>Username:</strong> %s</div>
                      <div><strong>Enrolment Number:</strong> %s</div>
                    </div>
                    <p style="margin:24px 0;">
                      <a href="%s" style="display:inline-block;padding:12px 24px;border-radius:8px;background:#1D4ED8;color:#FFFFFF;font-size:14px;font-weight:600;text-decoration:none;">
                        Sign in to your account
                      </a>
                    </p>
                    <p style="margin:0;font-size:12px;line-height:1.6;color:#64748B;">
                      You can now view your attendance, syllabus, assignments, exam schedule, and results from your student dashboard.
                    </p>
                  </div>
                </body>
                </html>
                """.formatted(
                HtmlUtils.htmlEscape(displayName),
                HtmlUtils.htmlEscape(user.getUsername()),
                HtmlUtils.htmlEscape(safeEnrolment),
                HtmlUtils.htmlEscape(loginLink)
        );

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
            helper.setFrom(fromAddress);
            helper.setTo(user.getEmail());
            helper.setSubject("Welcome to CodeX College ERP!");
            helper.setText(plainText, html);
            mailSender.send(message);
            log.info("Welcome email sent to student {}", user.getUsername());
        } catch (Exception ex) {
            log.error("Failed to send welcome email for student {}: {}", user.getUsername(), ex.getMessage());
        }
    }

    private String buildHtmlEmail(String safeName, String safeLink, String safeToken) {
        return """
                <!DOCTYPE html>
                <html lang="en">
                <body style="margin:0;padding:24px;background-color:#F4F7FC;font-family:'Segoe UI',Arial,sans-serif;color:#0F172A;">
                  <div style="max-width:520px;margin:0 auto;background:#FFFFFF;border:1px solid #E2E8F0;border-radius:14px;padding:32px;">
                    <h2 style="margin:0 0 12px;font-size:20px;color:#0F172A;">Reset your password</h2>
                    <p style="margin:0 0 16px;font-size:14px;line-height:1.6;color:#334155;">
                      Hello %s, we received a request to reset your CodeX College ERP password. Click the button below to choose a new password.
                    </p>
                    <p style="margin:24px 0;">
                      <a href="%s" style="display:inline-block;padding:12px 24px;border-radius:8px;background:#1D4ED8;color:#FFFFFF;font-size:14px;font-weight:600;text-decoration:none;">
                        Reset password
                      </a>
                    </p>
                    <p style="margin:0 0 8px;font-size:12px;color:#64748B;">Or paste this one-time reset token on the Reset Password page:</p>
                    <div style="padding:12px 14px;border-radius:8px;background:#F1F5F9;border:1px solid #CBD5E1;font-family:Consolas,Menlo,monospace;font-size:13px;word-break:break-all;color:#0F172A;">
                      %s
                    </div>
                    <p style="margin:20px 0 0;font-size:12px;line-height:1.6;color:#64748B;">
                      This link and token expire in <strong>30 minutes</strong> and can only be used once. If you did not request a password reset, you can safely ignore this email.
                    </p>
                  </div>
                </body>
                </html>
                """.formatted(safeName, safeLink, safeToken);
    }
}
