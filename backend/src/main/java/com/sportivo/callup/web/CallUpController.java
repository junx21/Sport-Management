package com.sportivo.callup.web;

import com.sportivo.callup.application.CallUpService;
import com.sportivo.callup.application.CallUpViews.CallUpBoard;
import com.sportivo.callup.application.CallUpViews.MyCallUp;
import com.sportivo.callup.application.LineUpService;
import com.sportivo.callup.web.dto.CallUpDtos.CallUpRequest;
import com.sportivo.callup.web.dto.CallUpDtos.LineUpRequest;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** UC-10, UC-11 and UC-12. */
@Tag(name = "Call-ups")
@RestController
@RequestMapping("/api/events/{eventId}")
public class CallUpController {

    private final CallUpService callUps;
    private final LineUpService lineUps;

    public CallUpController(CallUpService callUps, LineUpService lineUps) {
        this.callUps = callUps;
        this.lineUps = lineUps;
    }

    @GetMapping("/callup")
    public CallUpBoard board(@PathVariable Long eventId) {
        return callUps.board(eventId);
    }

    @PutMapping("/callup")
    public CallUpBoard saveDraft(@PathVariable Long eventId, @Valid @RequestBody CallUpRequest req) {
        return callUps.saveDraft(eventId, req.toCommand());
    }

    @PostMapping("/callup/publish")
    public CallUpBoard publish(@PathVariable Long eventId, @Valid @RequestBody CallUpRequest req) {
        return callUps.publish(eventId, req.toCommand());
    }

    @PostMapping("/callup/cancel")
    public CallUpBoard cancel(@PathVariable Long eventId) {
        return callUps.cancel(eventId);
    }

    @PutMapping("/lineup")
    public CallUpBoard publishLineUp(@PathVariable Long eventId, @Valid @RequestBody LineUpRequest req) {
        return lineUps.publish(eventId, req.formation(), req.toCommands());
    }

    @GetMapping("/callup/mine")
    public MyCallUp mine(@PathVariable Long eventId) {
        return callUps.mine(eventId);
    }
}
