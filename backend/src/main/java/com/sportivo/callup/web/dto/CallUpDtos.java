package com.sportivo.callup.web.dto;

import com.sportivo.callup.domain.CallUp;
import com.sportivo.shared.domain.FieldLimits;
import com.sportivo.callup.application.CallUpService;
import com.sportivo.callup.application.CallUpService.CallUpCommand;
import com.sportivo.callup.application.CallUpService.Selection;
import com.sportivo.callup.domain.CallUp.SlotCommand;
import com.sportivo.callup.domain.SlotRole;
import com.sportivo.club.domain.Position;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public interface CallUpDtos {


    record SelectionRequest(@NotNull Long playerId, boolean override) {
    }

    record CallUpRequest(@NotNull @Size(max = CallUpService.MAX_SELECTION) List<@Valid SelectionRequest> players,
                                @Size(max = FieldLimits.VENUE) String meetingPoint, Instant meetingTime,
                                Integer version) {

        public CallUpCommand toCommand() {
            return new CallUpCommand(players.stream().map(p -> new Selection(p.playerId(), p.override())).toList(),
                    meetingPoint, meetingTime, version);
        }
    }

    record SlotRequest(@NotNull Long playerId, @NotNull SlotRole role, Position position) {
    }

    record LineUpRequest(@NotBlank @Size(max = FieldLimits.FORMATION) String formation,
                                @NotNull @Size(max = CallUp.MAX_SQUAD_SIZE) List<@Valid SlotRequest> slots) {

        public List<SlotCommand> toCommands() {
            return slots.stream().map(s -> new SlotCommand(s.playerId(), s.role(), s.position())).toList();
        }
    }
}
