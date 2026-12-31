package edu.sst.campusequipmentlending.dto;

import edu.sst.campusequipmentlending.validation.TrimmedSize;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Partial update DTO for {@code LendingDeskProfile}.
 * Tracks whether each field was explicitly supplied in the JSON payload so that
 * omitted fields are preserved, explicit {@code null} values are rejected with 400,
 * {@code []} clears {@code supportedCategories}, and an empty object {@code {}} is a valid no-op.
 */
public class LendingDeskProfilePatchRequest {

    @TrimmedSize(min = 2, max = 100, message = "deskName must be between 2 and 100 characters")
    private String deskName;
    private boolean deskNameProvided;

    @Email(message = "email must be a valid email address")
    @TrimmedSize(max = 254, message = "email must be at most 254 characters")
    private String email;
    private boolean emailProvided;

    @TrimmedSize(min = 5, max = 1000, message = "equipmentSummary must be between 5 and 1000 characters")
    private String equipmentSummary;
    private boolean equipmentSummaryProvided;

    @Size(max = 10, message = "supportedCategories must contain at most 10 tags")
    private List<@NotBlank(message = "category tag must not be blank") @TrimmedSize(min = 1, max = 40, message = "category tag must be between 1 and 40 characters") String> supportedCategories;
    private boolean supportedCategoriesProvided;

    public String getDeskName() {
        return deskName;
    }

    public void setDeskName(String deskName) {
        this.deskName = deskName;
        this.deskNameProvided = true;
    }

    public boolean isDeskNameProvided() {
        return deskNameProvided;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email != null ? email.trim() : null;
        this.emailProvided = true;
    }

    public boolean isEmailProvided() {
        return emailProvided;
    }

    public String getEquipmentSummary() {
        return equipmentSummary;
    }

    public void setEquipmentSummary(String equipmentSummary) {
        this.equipmentSummary = equipmentSummary;
        this.equipmentSummaryProvided = true;
    }

    public boolean isEquipmentSummaryProvided() {
        return equipmentSummaryProvided;
    }

    public List<String> getSupportedCategories() {
        return supportedCategories;
    }

    public void setSupportedCategories(List<String> supportedCategories) {
        this.supportedCategories = supportedCategories;
        this.supportedCategoriesProvided = true;
    }

    public boolean isSupportedCategoriesProvided() {
        return supportedCategoriesProvided;
    }
}
