package com.sportivo.support;

import com.sportivo.shared.infrastructure.MailSender;
import org.springframework.mail.MailSendException;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Stores the messages in a list, or fails on demand (Section 4.2.2: this is how NFR-R3
 * is verified without a real mail server).
 */
public class FakeMailSender implements MailSender {

    public record Sent(String to, String subject, String html) {
    }

    private final List<Sent> sent = new CopyOnWriteArrayList<>();
    private final AtomicBoolean failing = new AtomicBoolean(false);
    private final AtomicInteger attempts = new AtomicInteger();

    @Override
    public void send(String to, String subject, String html) {
        attempts.incrementAndGet();
        if (failing.get()) {
            throw new MailSendException("SMTP server down");
        }
        sent.add(new Sent(to, subject, html));
    }

    public List<Sent> sent() {
        return List.copyOf(sent);
    }

    public List<Sent> sentTo(String email) {
        return sent.stream().filter(s -> s.to().equals(email)).toList();
    }

    public int attempts() {
        return attempts.get();
    }

    public void fail(boolean value) {
        failing.set(value);
    }

    public void reset() {
        sent.clear();
        attempts.set(0);
        failing.set(false);
    }
}
