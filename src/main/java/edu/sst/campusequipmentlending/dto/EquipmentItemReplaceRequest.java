package edu.sst.campusequipmentlending.dto;

import edu.sst.campusequipmentlending.validation.TrimmedSize;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record EquipmentItemReplaceRequest(
        @NotBlank(message = "assetName is required")
        @TrimmedSize(min = 2, max = 100, message = "assetName must be between 2 and 100 characters")
        String assetName,

        @NotBlank(message = "description is required")
        @TrimmedSize(min = 5, max = 1000, message = "description must be between 5 and 1000 characters")
        String description,

        @NotNull(message = "categories is required")
        @Size(max = 10, message = "categories must contain at most 10 tags")
        List<@NotBlank(message = "category tag must not be blank") @TrimmedSize(min = 1, max = 40, message = "category tag must be between 1 and 40 characters") String> categories,

        @NotNull(message = "ownerId is required")
        @Positive(message = "ownerId must be a positive integer")
        Long ownerId
) {
}
