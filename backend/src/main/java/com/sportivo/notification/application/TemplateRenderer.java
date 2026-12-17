package com.sportivo.notification.application;

import com.sportivo.notification.domain.NotificationTemplate;
import com.sportivo.notification.domain.RenderedMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;
import org.springframework.web.util.HtmlUtils;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.Locale;
import java.util.Map;

/**
 * Builds subject, text and HTML of a notification in Spanish or English (NFR-U3).
 * Texts are in i18n/notifications*.properties with {name} placeholders.
 */
@Component
public class TemplateRenderer {

    private final MessageSource messages;
    private final String frontendUrl;
    private final ZoneId zone;

    public TemplateRenderer(MessageSource messages, @Value("${sportivo.frontend-url}") String frontendUrl,
                            ZoneId clubZone) {
        this.messages = messages;
        this.frontendUrl = frontendUrl.endsWith("/") ? frontendUrl.substring(0, frontendUrl.length() - 1) : frontendUrl;
        this.zone = clubZone;
    }

    /** {@code path} is the front-end route the notification links to, for example /events/42. */
    public RenderedMessage render(NotificationTemplate template, Locale locale, Map<String, Object> data, String path) {
        String key = "notification." + template.name();
        String subject = fill(messages.getMessage(key + ".subject", null, locale), data, locale);
        String text = fill(messages.getMessage(key + ".body", null, locale), data, locale);
        String link = path == null ? null : frontendUrl + path;
        return new RenderedMessage(template, subject, text, html(subject, text, link, locale), link);
    }

    private String fill(String pattern, Map<String, Object> data, Locale locale) {
        String result = pattern;
        for (var entry : data.entrySet()) {
            result = result.replace("{" + entry.getKey() + "}", format(entry.getValue(), locale));
        }
        return result;
    }

    private String format(Object value, Locale locale) {
        if (value == null) {
            return "";
        }
        if (value instanceof Instant instant) {
            return DateTimeFormatter.ofLocalizedDateTime(FormatStyle.FULL, FormatStyle.SHORT)
                    .withLocale(locale).withZone(zone).format(instant);
        }
        return value.toString();
    }

    private String html(String subject, String text, String link, Locale locale) {
        String button = link == null ? "" : """
                <p><a href="%s" style="background:#0b6e4f;color:#fff;padding:10px 18px;border-radius:6px;\
                text-decoration:none;display:inline-block">%s</a></p>"""
                .formatted(HtmlUtils.htmlEscape(link), HtmlUtils.htmlEscape(
                        messages.getMessage("notification.open", null, locale)));
        return """
                <!DOCTYPE html><html><body style="font-family:Arial,sans-serif;color:#1b1b1b;max-width:560px">
                <h2 style="color:#0b6e4f">%s</h2><p style="white-space:pre-line">%s</p>%s
                <hr><p style="font-size:12px;color:#555">Sportivo</p></body></html>"""
                .formatted(HtmlUtils.htmlEscape(subject), HtmlUtils.htmlEscape(text), button);
    }
}
