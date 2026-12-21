package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

/**
 * Partial update DTO for {@code EquipmentItem}.
 * Omitted or explicit {@code null} fields preserve the existing value.
 */
public record EquipmentItemPatchRequest(
        String assetName,
        String description,
        List<@NotBlank(message = "category must not be blank") String> categories,
        Long ownerId
) {
}
