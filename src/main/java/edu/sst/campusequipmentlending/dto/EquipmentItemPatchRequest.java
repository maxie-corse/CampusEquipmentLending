package edu.sst.campusequipmentlending.dto;

import edu.sst.campusequipmentlending.validation.TrimmedSize;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Partial update DTO for {@code EquipmentItem}.
 * Tracks whether each field was explicitly supplied in the JSON payload so that
 * omitted fields are preserved, explicit {@code null} values are rejected with 400,
 * {@code []} clears {@code categories}, and an empty object {@code {}} is a valid no-op.
 */
public class EquipmentItemPatchRequest {

    @TrimmedSize(min = 2, max = 100, message = "assetName must be between 2 and 100 characters")
    private String assetName;
    private boolean assetNameProvided;

    @TrimmedSize(min = 5, max = 1000, message = "description must be between 5 and 1000 characters")
    private String description;
    private boolean descriptionProvided;

    @Size(max = 10, message = "categories must contain at most 10 tags")
    private List<@NotBlank(message = "category tag must not be blank") @TrimmedSize(min = 1, max = 40, message = "category tag must be between 1 and 40 characters") String> categories;
    private boolean categoriesProvided;

    @Positive(message = "ownerId must be a positive integer")
    private Long ownerId;
    private boolean ownerIdProvided;

    public String getAssetName() {
        return assetName;
    }

    public void setAssetName(String assetName) {
        this.assetName = assetName;
        this.assetNameProvided = true;
    }

    public boolean isAssetNameProvided() {
        return assetNameProvided;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
        this.descriptionProvided = true;
    }

    public boolean isDescriptionProvided() {
        return descriptionProvided;
    }

    public List<String> getCategories() {
        return categories;
    }

    public void setCategories(List<String> categories) {
        this.categories = categories;
        this.categoriesProvided = true;
    }

    public boolean isCategoriesProvided() {
        return categoriesProvided;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(Long ownerId) {
        this.ownerId = ownerId;
        this.ownerIdProvided = true;
    }

    public boolean isOwnerIdProvided() {
        return ownerIdProvided;
    }
}
