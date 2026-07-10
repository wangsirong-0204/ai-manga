package org.jeecg.ai.drama.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.util.Properties;

/**
 * 邮件发送器配置
 * 当 mail.host 为默认值（smtp.yourmail.com）时，使用一个最小配置的发件器
 */
@Configuration
public class MailSenderConfig {

    @Bean
    public JavaMailSender javaMailSender(MailConfig mailConfig) {
        JavaMailSenderImpl sender = new JavaMailSenderImpl();
        sender.setHost(mailConfig.getHost());
        sender.setPort(mailConfig.getPort());
        sender.setUsername(mailConfig.getUser());
        sender.setPassword(mailConfig.getPass());

        Properties props = sender.getJavaMailProperties();
        props.put("mail.transport.protocol", "smtp");
        props.put("mail.smtp.auth", "true");
        if (mailConfig.isSecure()) {
            props.put("mail.smtp.ssl.enable", "true");
        }
        props.put("mail.smtp.connectiontimeout", "10000");
        props.put("mail.smtp.timeout", "10000");
        props.put("mail.smtp.writetimeout", "10000");
        // 开发环境下不校验证书
        props.put("mail.smtp.ssl.trust", "*");

        return sender;
    }
}
