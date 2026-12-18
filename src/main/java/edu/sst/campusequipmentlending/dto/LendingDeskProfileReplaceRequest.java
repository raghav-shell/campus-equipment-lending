package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.Set;

/** Full editable state: PUT overwrites every field, so every field is required. */
public record LendingDeskProfileReplaceRequest(
        @NotBlank @Size(max = 150) String deskName,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 1000) String equipmentSummary,
        @NotEmpty Set<@NotBlank @Size(max = 50) String> supportedCategories) {
}
