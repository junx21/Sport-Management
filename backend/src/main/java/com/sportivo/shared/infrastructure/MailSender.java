package com.sportivo.shared.infrastructure;

/** Port for sending e-mails (hexagonal style, Section 3.1). Tests replace it with a fake. */
public interface MailSender {

    void send(String to, String subject, String html);
}
