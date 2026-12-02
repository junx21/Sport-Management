package com.sportivo.callup.web.dto;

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

public final class CallUpDtos {

    private CallUpDtos() {
    }

    public record SelectionRequest(@NotNull Long playerId, boolean override) {
    }

    public record CallUpRequest(@NotNull @Size(max = 40) List<@Valid SelectionRequest> players,
                                @Size(max = 150) String meetingPoint, Instant meetingTime) {

        public CallUpCommand toCommand() {
            return new CallUpCommand(players.stream().map(p -> new Selection(p.playerId(), p.override())).toList(),
                    meetingPoint, meetingTime);
        }
    }

    public record SlotRequest(@NotNull Long playerId, @NotNull SlotRole role, Position position) {
    }

    public record LineUpRequest(@NotBlank @Size(max = 10) String formation,
                                @NotNull @Size(max = 18) List<@Valid SlotRequest> slots) {

        public List<SlotCommand> toCommands() {
            return slots.stream().map(s -> new SlotCommand(s.playerId(), s.role(), s.position())).toList();
        }
    }
}
