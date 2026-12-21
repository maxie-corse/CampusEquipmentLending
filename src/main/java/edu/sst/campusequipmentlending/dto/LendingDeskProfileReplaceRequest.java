package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record LendingDeskProfileReplaceRequest(
        @NotBlank(message = "deskName is required")
        String deskName,

        @NotBlank(message = "email is required")
        @Email(message = "email must be a valid email address")
        String email,

        @NotBlank(message = "equipmentSummary is required")
        String equipmentSummary,

        @NotEmpty(message = "supportedCategories must contain at least one category")
        List<@NotBlank(message = "category must not be blank") String> supportedCategories
) {
}
