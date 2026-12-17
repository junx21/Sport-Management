package com.sportivo.notification.web;

import com.sportivo.notification.application.DeliveryReport;
import com.sportivo.notification.application.DeliveryStatsService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** G5: delivery rate of the notifications, for club managers. */
@Tag(name = "Notifications")
@RestController
@RequestMapping("/api/notifications/delivery-stats")
public class DeliveryStatsController {

    private final DeliveryStatsService stats;

    public DeliveryStatsController(DeliveryStatsService stats) {
        this.stats = stats;
    }

    @GetMapping
    public DeliveryReport report(@RequestParam(defaultValue = "" + DeliveryStatsService.DEFAULT_DAYS) int days) {
        return stats.report(days);
    }
}
