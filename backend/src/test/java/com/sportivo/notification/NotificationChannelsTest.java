package com.sportivo.notification;

import com.sportivo.notification.application.NotificationService;
import com.sportivo.notification.application.RecipientResolver;
import com.sportivo.notification.application.TemplateRenderer;
import com.sportivo.notification.channel.EmailChannel;
import com.sportivo.notification.channel.InAppChannel;
import com.sportivo.notification.application.DeliveryException;
import com.sportivo.notification.application.DeliveryFailureLog;
import com.sportivo.notification.application.NotificationChannel;
import com.sportivo.notification.domain.NotificationTemplate;
import com.sportivo.notification.domain.Recipient;
import com.sportivo.notification.domain.RenderedMessage;
import com.sportivo.notification.persistence.NotificationRepository;
import com.sportivo.security.application.CurrentUser;
import com.sportivo.support.FakeMailSender;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/** Strategy pattern (Section 4.2.2): rules of each channel and isolation of failures. */
class NotificationChannelsTest {

    private static final Recipient WITH_EMAIL = new Recipient(1L, "a@test.com", Locale.ENGLISH, true);
    private static final Recipient NO_EMAIL = new Recipient(2L, "b@test.com", Locale.ENGLISH, false);
    private static final Recipient GUEST = new Recipient(null, "c@test.com", Locale.ENGLISH, true);

    private final Clock clock = Clock.fixed(Instant.parse("2026-12-01T10:00:00Z"), ZoneOffset.UTC);

    /** UT-12 */
    @Test
    void inAppCannotBeDisabledButNeedsAnAccount() {
        InAppChannel inApp = new InAppChannel(mock(NotificationRepository.class), clock);
        assertThat(inApp.supports(NO_EMAIL, NotificationTemplate.AVAILABILITY_REMINDER)).isTrue();
        assertThat(inApp.supports(GUEST, NotificationTemplate.INVITATION)).isFalse();
    }

    /** UT-11 */
    @Test
    void emailRespectsThePreferenceExceptForMandatoryTemplates() {
        EmailChannel email = new EmailChannel(new FakeMailSender());
        assertThat(email.supports(WITH_EMAIL, NotificationTemplate.AVAILABILITY_REMINDER)).isTrue();
        assertThat(email.supports(NO_EMAIL, NotificationTemplate.AVAILABILITY_REMINDER)).isFalse();
        assertThat(email.supports(NO_EMAIL, NotificationTemplate.INVITATION)).isTrue();
        assertThat(email.supports(new Recipient(3L, "deleted-x@deleted.invalid", Locale.ENGLISH, true),
                NotificationTemplate.ANNOUNCEMENT)).isFalse();
    }

    /** W3: a failing channel throws DeliveryException, which is recorded and does not stop the others. */
    @Test
    void aFailingChannelDoesNotStopTheOthers() {
        NotificationRepository repository = mock(NotificationRepository.class);
        FakeMailSender mail = new FakeMailSender();
        mail.fail(true);
        List<NotificationChannel> channels = List.of(new EmailChannel(mail), new InAppChannel(repository, clock));
        DeliveryFailureLog failures = mock(DeliveryFailureLog.class);
        NotificationService service = new NotificationService(channels, mock(RecipientResolver.class), renderer(),
                repository, mock(CurrentUser.class), clock, failures);

        service.send(List.of(WITH_EMAIL), NotificationTemplate.ANNOUNCEMENT,
                Map.of("team", "U14", "title", "Hi", "body", "Text"), "/teams/1/announcements");

        assertThat(mail.attempts()).isEqualTo(1); // no Spring proxy here, so no retry
        verify(repository).save(any());
        // W3: the failure is recorded (for the delivery rate of G5) and the in-app delivery is counted
        verify(failures).record(eq(EmailChannel.CHANNEL_NAME), eq(1L), eq(NotificationTemplate.ANNOUNCEMENT),
                any(DeliveryException.class));
        verify(failures).delivered(InAppChannel.CHANNEL_NAME);
    }

    @Test
    void templatesAreRenderedInTheLanguageOfTheRecipient() {
        TemplateRenderer renderer = renderer();
        RenderedMessage es = renderer.render(NotificationTemplate.EVENT_CANCELLED, Locale.forLanguageTag("es"),
                Map.of("title", "U14 - Rival", "date", Instant.parse("2026-12-12T10:00:00Z")), "/events/1");
        RenderedMessage en = renderer.render(NotificationTemplate.EVENT_CANCELLED, Locale.ENGLISH,
                Map.of("title", "U14 - Rival", "date", Instant.parse("2026-12-12T10:00:00Z")), "/events/1");
        assertThat(es.subject()).isEqualTo("Evento cancelado: U14 - Rival");
        assertThat(en.subject()).isEqualTo("Event cancelled: U14 - Rival");
        assertThat(es.link()).isEqualTo("https://app.test/events/1");
        assertThat(es.html()).contains("https://app.test/events/1").doesNotContain("{date}");
    }

    @Test
    void htmlIsEscaped() {
        RenderedMessage m = renderer().render(NotificationTemplate.ANNOUNCEMENT, Locale.ENGLISH,
                Map.of("team", "U14", "title", "<b>x</b>", "body", "<script>alert(1)</script>"), null);
        assertThat(m.html()).doesNotContain("<script>").contains("&lt;script&gt;");
    }

    private static TemplateRenderer renderer() {
        ResourceBundleMessageSource source = new ResourceBundleMessageSource();
        source.setBasename("i18n/notifications");
        source.setDefaultEncoding("UTF-8");
        source.setFallbackToSystemLocale(false);
        return new TemplateRenderer(source, "https://app.test/", ZoneId.of("Europe/Madrid"));
    }
}
