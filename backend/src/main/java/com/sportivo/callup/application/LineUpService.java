package com.sportivo.callup.application;

import com.sportivo.calendar.application.EventView;
import com.sportivo.callup.application.CallUpViews.CallUpBoard;
import com.sportivo.callup.domain.CallUp;
import com.sportivo.callup.domain.CallUp.SlotCommand;
import com.sportivo.callup.domain.LineUpPublished;
import com.sportivo.callup.persistence.CallUpRepository;
import com.sportivo.security.application.AuthorizationService;
import com.sportivo.shared.domain.BusinessRuleException;
import com.sportivo.shared.domain.NotFoundException;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.List;
import java.util.Optional;

/** UC-11 Build and publish line-up. */
@Service
public class LineUpService {

    private static final String FORMATION_PATTERN = "\\d(-\\d){1,4}";

    private final CallUpRepository callUps;
    private final CallUpService callUpService;
    private final AuthorizationService authz;
    private final ApplicationEventPublisher publisher;
    private final Clock clock;

    public LineUpService(CallUpRepository callUps, CallUpService callUpService, AuthorizationService authz,
                         ApplicationEventPublisher publisher, Clock clock) {
        this.callUps = callUps;
        this.callUpService = callUpService;
        this.authz = authz;
        this.publisher = publisher;
        this.clock = clock;
    }

    @Transactional
    public CallUpBoard publish(Long eventId, String formation, List<SlotCommand> slots) {
        EventView event = callUpService.requireMatch(eventId);
        authz.requireStaffOfTeam(event.teamId());
        if (formation == null || !formation.matches(FORMATION_PATTERN)) {
            throw new BusinessRuleException("INVALID_FORMATION", "Use a formation like 4-3-3.");
        }
        CallUp callUp = callUps.findByEventId(eventId)
                .orElseThrow(() -> new NotFoundException("Call-up", eventId));
        if (!callUp.getLineUp().isEmpty()) {
            // delete the old slots first: same primary keys and a unique goalkeeper index
            callUp.clearLineUp();
            callUps.flush();
        }
        callUp.publishLineUp(formation, slots); // the state checks the UC-11 rules
        callUps.saveAndFlush(callUp);
        publisher.publishEvent(new LineUpPublished(callUp.getId(), eventId, callUp.playerIds(), clock.instant()));
        return callUpService.toBoard(event, Optional.of(callUp));
    }
}
