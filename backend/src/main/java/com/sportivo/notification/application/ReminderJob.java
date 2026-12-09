package com.sportivo.notification.application;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Scheduler of UC-14: every 15 minutes. */
@Component
public class ReminderJob {

    private final ReminderService reminders;

    public ReminderJob(ReminderService reminders) {
        this.reminders = reminders;
    }

    @Scheduled(cron = "${sportivo.reminders.cron}", zone = "${sportivo.zone}")
    public void run() {
        reminders.sendDueReminders();
    }
}
