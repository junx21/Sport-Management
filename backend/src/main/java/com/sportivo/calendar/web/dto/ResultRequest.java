package com.sportivo.calendar.web.dto;

import com.sportivo.calendar.domain.MatchDetail;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Final score of a match, seen from the team: goals for and goals against. */
public record ResultRequest(@NotNull @Min(0) @Max(MatchDetail.MAX_GOALS) Integer goalsFor,
                            @NotNull @Min(0) @Max(MatchDetail.MAX_GOALS) Integer goalsAgainst) {
}
