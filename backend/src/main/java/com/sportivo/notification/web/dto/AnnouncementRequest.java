package com.sportivo.notification.web.dto;

import com.sportivo.shared.domain.FieldLimits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AnnouncementRequest(@NotBlank @Size(max = FieldLimits.TITLE) String title,
                                  @NotBlank @Size(max = FieldLimits.BODY) String body, boolean pinned) {
}
