package com.sportivo.club.web;

import com.sportivo.club.application.ClubViews.ActablePlayer;
import com.sportivo.club.application.ClubViews.ChildView;
import com.sportivo.club.application.ClubViews.ParentLinkView;
import com.sportivo.club.application.ParentLinkService;
import com.sportivo.club.web.dto.ClubDtos.AddChildRequest;
import com.sportivo.club.web.dto.ClubDtos.IdResponse;
import com.sportivo.club.web.dto.ClubDtos.PlayerDataRequest;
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

/** UC-04 Link parent to child. */
@Tag(name = "Parent links")
@RestController
public class ParentLinkController {

    private final ParentLinkService links;

    public ParentLinkController(ParentLinkService links) {
        this.links = links;
    }

    @GetMapping("/api/me/children")
    public List<ChildView> myChildren() {
        return links.myChildren();
    }

    @GetMapping("/api/me/players")
    public List<ActablePlayer> myPlayers() {
        return links.myPlayers();
    }

    @PostMapping("/api/teams/{teamId}/children")
    @ResponseStatus(HttpStatus.CREATED)
    public IdResponse addChild(@PathVariable Long teamId, @Valid @RequestBody AddChildRequest req) {
        return new IdResponse(links.addChild(teamId, req.existingPlayerId(), req.firstName(), req.lastName(),
                req.birthDate(), req.guardianConsent()));
    }

    @GetMapping("/api/teams/{teamId}/parent-links")
    public List<ParentLinkView> pending(@PathVariable Long teamId) {
        return links.pendingForTeam(teamId);
    }

    @PostMapping("/api/parent-links/{parentUserId}/{playerId}/approve")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void approve(@PathVariable Long parentUserId, @PathVariable Long playerId) {
        links.approve(parentUserId, playerId);
    }

    @PostMapping("/api/parent-links/{parentUserId}/{playerId}/reject")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void reject(@PathVariable Long parentUserId, @PathVariable Long playerId) {
        links.reject(parentUserId, playerId);
    }

    @PatchMapping("/api/players/{playerId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void correct(@PathVariable Long playerId, @Valid @RequestBody PlayerDataRequest req) {
        links.correctPlayer(playerId, req.firstName(), req.lastName(), req.birthDate());
    }

    @DeleteMapping("/api/players/{playerId}/personal-data")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void erase(@PathVariable Long playerId) {
        links.erasePlayer(playerId);
    }
}
