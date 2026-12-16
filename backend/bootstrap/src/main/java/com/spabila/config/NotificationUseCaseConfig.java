package com.spabila.config;

import com.spabila.application.notification.AccountNotifier;
import com.spabila.application.notification.BookingNotifier;
import com.spabila.application.notification.NotificationGate;
import com.spabila.application.notification.usecase.GetNotificationPreferencesService;
import com.spabila.application.notification.usecase.GetNotificationSettingsService;
import com.spabila.application.notification.usecase.GetNotificationUsageService;
import com.spabila.application.notification.usecase.UpdateNotificationPreferencesService;
import com.spabila.application.notification.usecase.UpdateNotificationSettingsService;
import com.spabila.domain.notification.port.in.GetNotificationPreferencesUseCase;
import com.spabila.domain.notification.port.in.GetNotificationSettingsUseCase;
import com.spabila.domain.notification.port.in.GetNotificationUsageUseCase;
import com.spabila.domain.notification.port.in.UpdateNotificationPreferencesUseCase;
import com.spabila.domain.notification.port.in.UpdateNotificationSettingsUseCase;
import com.spabila.domain.notification.port.out.NotificationPreferencesPort;
import com.spabila.domain.notification.port.out.NotificationSettingsPort;
import com.spabila.domain.notification.service.NotificationPolicy;
import com.spabila.application.notification.usecase.DispatchPendingNotificationsService;
import com.spabila.domain.notification.port.in.DispatchPendingNotificationsUseCase;
import com.spabila.domain.notification.port.out.EmailSenderPort;
import com.spabila.domain.location.port.out.LocationPort;
import com.spabila.domain.notification.port.out.NotificationOutboxPort;
import com.spabila.domain.notification.port.out.NotificationPort;
import com.spabila.domain.space.port.out.SpacePort;
import com.spabila.domain.user.port.out.UserPort;
import com.spabila.domain.notification.service.NotificationFactory;
import com.spabila.mail.smtp.SmtpEmailSenderAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.time.Clock;
import java.util.Properties;

@Configuration
class NotificationUseCaseConfig {

    private static final Logger log = LoggerFactory.getLogger(NotificationUseCaseConfig.class);

    @Bean
    NotificationFactory notificationFactory(Clock clock) {
        return new NotificationFactory(clock);
    }

    @Bean
    NotificationGate notificationGate(NotificationPort notifications, NotificationSettingsPort settings,
                                      NotificationPreferencesPort preferences) {
        return new NotificationGate(notifications, settings, preferences, new NotificationPolicy());
    }

    @Bean
    BookingNotifier bookingNotifier(UserPort users, SpacePort spaces, LocationPort locations,
                                    NotificationGate gate, NotificationFactory factory) {
        return new BookingNotifier(users, spaces, locations, gate, factory);
    }

    @Bean
    AccountNotifier accountNotifier(UserPort users, NotificationGate gate, NotificationFactory factory) {
        return new AccountNotifier(users, gate, factory);
    }

    @Bean
    GetNotificationPreferencesUseCase getNotificationPreferences(NotificationPreferencesPort preferences) {
        return new GetNotificationPreferencesService(preferences);
    }

    @Bean
    UpdateNotificationPreferencesUseCase updateNotificationPreferences(NotificationPreferencesPort preferences) {
        return new UpdateNotificationPreferencesService(preferences);
    }

    @Bean
    GetNotificationSettingsUseCase getNotificationSettings(NotificationSettingsPort settings) {
        return new GetNotificationSettingsService(settings);
    }

    @Bean
    UpdateNotificationSettingsUseCase updateNotificationSettings(NotificationSettingsPort settings) {
        return new UpdateNotificationSettingsService(settings);
    }

    @Bean
    GetNotificationUsageUseCase getNotificationUsage(NotificationOutboxPort outbox, Clock clock) {
        return new GetNotificationUsageService(outbox, clock);
    }

    @Bean
    DispatchPendingNotificationsUseCase dispatchPendingNotifications(NotificationOutboxPort outbox,
                                                                     EmailSenderPort sender, Clock clock) {
        return new DispatchPendingNotificationsService(outbox, sender, clock);
    }

    /** Sin SPABILA_MAIL_HOST (o sin remitente) no hay envío: los avisos se guardan y esperan en la bandeja. */
    @Bean
    EmailSenderPort emailSender(Clock clock,
                                @Value("${spabila.mail.host:}") String host,
                                @Value("${spabila.mail.port:587}") int port,
                                @Value("${spabila.mail.username:}") String username,
                                @Value("${spabila.mail.password:}") String password,
                                @Value("${spabila.mail.from:}") String from,
                                @Value("${spabila.mail.starttls:true}") boolean starttls,
                                @Value("${spabila.public-url:}") String publicUrl) {
        if (host.isBlank() || from.isBlank()) {
            log.warn("Correo no configurado (SPABILA_MAIL_HOST y SPABILA_MAIL_FROM): los avisos no se enviarán");
            return new SmtpEmailSenderAdapter(null, from, publicUrl, clock);
        }
        var sender = new JavaMailSenderImpl();
        sender.setHost(host);
        sender.setPort(port);
        sender.setDefaultEncoding("UTF-8");
        Properties props = sender.getJavaMailProperties();
        props.put("mail.smtp.connectiontimeout", "10000");
        props.put("mail.smtp.timeout", "15000");
        props.put("mail.smtp.writetimeout", "15000");
        if (!username.isBlank()) {
            sender.setUsername(username);
            sender.setPassword(password);
            props.put("mail.smtp.auth", "true");
        }
        props.put("mail.smtp.starttls.enable", String.valueOf(starttls));
        log.info("Correo configurado: {}:{} (STARTTLS {})", host, port, starttls);
        return new SmtpEmailSenderAdapter(sender, from, publicUrl, clock);
    }
}
