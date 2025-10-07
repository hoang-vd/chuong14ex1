package murach.util;

import java.util.Properties;
import javax.mail.*;
import javax.mail.internet.*;

public class MailUtilGmail {

    public static void sendMail(String to, String from,
            String subject, String body, boolean bodyIsHTML)
            throws MessagingException {
        
        // 1 - get a mail session (Gmail modern settings with STARTTLS)
        // Gmail sender credentials (practice exercise hard-coded as requested).
        // NOTE: For production, NEVER hard-code credentials.
            // Cập nhật tài khoản gửi theo yêu cầu mới
            String gmailUser = "bookiecake.vn@gmail.com";
            String gmailPass = "tykr suyr mruc lkpi"; // App password (nếu lỗi thử bỏ khoảng trắng)

        // Tạo session lần đầu (SSL 465). Nếu thất bại sẽ fallback sang STARTTLS 587.
        Session session;
        MessagingException firstException = null;
        try {
            Properties props = new Properties();
            props.put("mail.transport.protocol", "smtp");
            props.put("mail.smtp.host", "smtp.gmail.com");
            props.put("mail.smtp.port", "465");
            props.put("mail.smtp.auth", "true");
            props.put("mail.smtp.ssl.enable", "true");
            props.put("mail.smtp.starttls.enable", "false");
            props.put("mail.smtp.ssl.trust", "smtp.gmail.com");
            // Ép buộc TLS versions hiện đại (JavaMail sẽ dùng JSSE)
            props.put("mail.smtp.ssl.protocols", "TLSv1.2 TLSv1.3");
            props.put("mail.smtp.connectiontimeout", "10000");
            props.put("mail.smtp.timeout", "10000");

            session = Session.getInstance(props, new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(gmailUser, gmailPass);
                }
            });
            session.setDebug(true);

            // Thử gửi với cấu hình SSL 465
            sendInternal(session, to, from, subject, body, bodyIsHTML);
            return; // nếu thành công thì kết thúc luôn
        } catch (MessagingException ex) {
            firstException = ex; // lưu lại để nối thông tin nếu fallback cũng fail
        }

        // Fallback STARTTLS 587
        Properties props2 = new Properties();
        props2.put("mail.transport.protocol", "smtp");
        props2.put("mail.smtp.host", "smtp.gmail.com");
        props2.put("mail.smtp.port", "587");
        props2.put("mail.smtp.auth", "true");
    props2.put("mail.smtp.starttls.enable", "true");
    props2.put("mail.smtp.starttls.required", "true");
    props2.put("mail.smtp.ssl.trust", "smtp.gmail.com");
    props2.put("mail.smtp.ssl.protocols", "TLSv1.2 TLSv1.3");
        props2.put("mail.smtp.connectiontimeout", "10000");
        props2.put("mail.smtp.timeout", "10000");
        session = Session.getInstance(props2, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(gmailUser, gmailPass);
            }
        });
        session.setDebug(true);
        try {
            sendInternal(session, to, from, subject, body, bodyIsHTML);
        } catch (MessagingException second) {
            // Gộp lỗi để dễ debug trong log servlet
            MessagingException combined = new MessagingException(
                "Gửi Gmail thất bại cả 2 chế độ (SSL 465 và STARTTLS 587). First: " + firstException.getMessage() + "; Second: " + second.getMessage(), second);
            combined.setNextException(firstException);
            throw combined;
        }

        // 2 - create a message
        Message message = new MimeMessage(session);
        message.setSubject(subject);
        if (bodyIsHTML) {
            message.setContent(body, "text/html");
        } else {
            message.setText(body);
        }

        // 3 - address the message
        Address fromAddress = new InternetAddress(from);
        Address toAddress = new InternetAddress(to);
        message.setFrom(fromAddress);
        message.setRecipient(Message.RecipientType.TO, toAddress);

        // 4 - send the message
        // (Không dùng block này nữa, logic gửi chuyển sang hàm sendInternal)
    }

    private static void sendInternal(Session session, String to, String from,
                                     String subject, String body, boolean bodyIsHTML) throws MessagingException {
        Message message = new MimeMessage(session);
        message.setSubject(subject);
        if (bodyIsHTML) {
            message.setContent(body, "text/html; charset=UTF-8");
        } else {
            // Thiết lập plain text có charset
            message.setContent(body, "text/plain; charset=UTF-8");
        }
        message.setFrom(new InternetAddress(from));
        message.setRecipient(Message.RecipientType.TO, new InternetAddress(to));

        Transport transport = session.getTransport("smtp");
        try {
            transport.connect();
            transport.sendMessage(message, message.getAllRecipients());
        } finally {
            try { transport.close(); } catch (Exception ignored) {}
        }
    }
}
