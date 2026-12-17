package com.sportivo.availability.web;

import com.sportivo.availability.application.AbsenceService;
import com.sportivo.availability.application.AvailabilityViews.AbsenceView;
import com.sportivo.availability.web.dto.AvailabilityDtos.AbsenceRequest;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** UC-09 Register a date-range absence. */
@Tag(name = "Availability")
@RestController
public class AbsenceController {

    private final AbsenceService absences;

    public AbsenceController(AbsenceService absences) {
        this.absences = absences;
    }

    @PostMapping("/api/players/{playerId}/absences")
    @ResponseStatus(HttpStatus.CREATED)
    public AbsenceView register(@PathVariable Long playerId, @Valid @RequestBody AbsenceRequest req) {
        return absences.register(playerId, req.startDate(), req.endDate(), req.category(), req.note());
    }

    @GetMapping("/api/players/{playerId}/absences")
    public List<AbsenceView> ofPlayer(@PathVariable Long playerId) {
        return absences.ofPlayer(playerId);
    }

    @GetMapping("/api/teams/{teamId}/absences")
    public List<AbsenceView> ofTeam(@PathVariable Long teamId) {
        return absences.ofTeam(teamId);
    }

    @PutMapping("/api/absences/{absenceId}")
    public AbsenceView update(@PathVariable Long absenceId, @Valid @RequestBody AbsenceRequest req) {
        return absences.update(absenceId, req.startDate(), req.endDate(), req.category(), req.note());
    }

    @DeleteMapping("/api/absences/{absenceId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable Long absenceId) {
        absences.cancel(absenceId);
    }
}
