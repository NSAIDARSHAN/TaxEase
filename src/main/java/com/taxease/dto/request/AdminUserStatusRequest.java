package com.taxease.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Admin Request Payload for Toggling User Active/Suspended Status.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminUserStatusRequest {

    @NotNull(message = "Active status flag must be provided")
    private Boolean active;

    private String reason;
}
