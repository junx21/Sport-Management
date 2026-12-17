package com.sportivo.notification.web;

import com.sportivo.notification.application.AnnouncementService;
import com.sportivo.notification.application.AnnouncementService.AnnouncementView;
import com.sportivo.notification.web.dto.AnnouncementRequest;
import com.sportivo.notification.web.dto.PinRequest;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** UC-13 Post an announcement. */
@Tag(name = "Announcements")
@RestController
public class AnnouncementController {

    private final AnnouncementService announcements;

    public AnnouncementController(AnnouncementService announcements) {
        this.announcements = announcements;
    }

    @GetMapping("/api/teams/{teamId}/announcements")
    public List<AnnouncementView> list(@PathVariable Long teamId) {
        return announcements.ofTeam(teamId);
    }

    @PostMapping("/api/teams/{teamId}/announcements")
    @ResponseStatus(HttpStatus.CREATED)
    public AnnouncementView post(@PathVariable Long teamId, @Valid @RequestBody AnnouncementRequest req) {
        return announcements.post(teamId, req.title(), req.body(), req.pinned());
    }

    @PatchMapping("/api/announcements/{id}")
    public AnnouncementView pin(@PathVariable Long id, @RequestBody PinRequest req) {
        return announcements.setPinned(id, req.pinned());
    }

    @DeleteMapping("/api/announcements/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        announcements.delete(id);
    }
}
