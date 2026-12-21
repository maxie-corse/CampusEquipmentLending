package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

import java.util.List;

/**
 * Partial update DTO for {@code LendingDeskProfile}.
 * Omitted or explicit {@code null} fields preserve the existing value.
 */
public record LendingDeskProfilePatchRequest(
        String deskName,

        @Email(message = "email must be a valid email address")
        String email,

        String equipmentSummary,

        List<@NotBlank(message = "category must not be blank") String> supportedCategories
) {
}
