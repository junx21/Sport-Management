package com.sportivo.club.web;

import com.sportivo.club.application.ClubViews.InvitationPreview;
import com.sportivo.club.application.ClubViews.InvitationView;
import com.sportivo.club.application.InvitationService;
import com.sportivo.club.application.MembershipService;
import com.sportivo.club.application.MembershipService.AcceptCommand;
import com.sportivo.club.web.dto.ClubDtos.AcceptInvitationRequest;
import com.sportivo.club.web.dto.ClubDtos.AcceptInvitationResponse;
import com.sportivo.club.web.dto.ClubDtos.InviteRequest;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** UC-03 Invite members to a team. */
@Tag(name = "Invitations")
@RestController
public class InvitationController {

    private final InvitationService invitations;
    private final MembershipService membership;

    public InvitationController(InvitationService invitations, MembershipService membership) {
        this.invitations = invitations;
        this.membership = membership;
    }

    @PostMapping("/api/teams/{teamId}/invitations")
    @ResponseStatus(HttpStatus.CREATED)
    public List<InvitationView> invite(@PathVariable Long teamId, @Valid @RequestBody InviteRequest req) {
        return invitations.invite(teamId, req.emails(), req.role());
    }

    @GetMapping("/api/teams/{teamId}/invitations")
    public List<InvitationView> pending(@PathVariable Long teamId) {
        return invitations.pending(teamId);
    }

    @DeleteMapping("/api/invitations/{invitationId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revoke(@PathVariable Long invitationId) {
        invitations.revoke(invitationId);
    }

    @GetMapping("/api/public/invitations/{token}")
    public InvitationPreview preview(@PathVariable String token) {
        return invitations.preview(token);
    }

    @PostMapping("/api/invitations/{token}/accept")
    public AcceptInvitationResponse accept(@PathVariable String token,
                                           @Valid @RequestBody AcceptInvitationRequest req) {
        Long teamId = membership.accept(token, new AcceptCommand(req.firstName(), req.lastName(), req.birthDate(),
                req.existingPlayerId(), req.guardianConsent()));
        return new AcceptInvitationResponse(teamId);
    }
}
