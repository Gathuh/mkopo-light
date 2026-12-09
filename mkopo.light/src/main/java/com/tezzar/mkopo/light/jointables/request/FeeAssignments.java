package com.tezzar.mkopo.light.jointables.request;

import com.tezzar.mkopo.light.jointables.enums.FeeResolutionMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record FeeAssignments(
        @NotBlank(message = "Fee ID cannot be blank")
        String feeId,

        @NotNull(message = "Fee resolution mode cannot be null")
        FeeResolutionMode feeResolutionMode
) {
}
