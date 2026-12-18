package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;

/** Full editable state: PUT overwrites every field, so every field is required. */
public record EquipmentItemReplaceRequest(
        @NotBlank @Size(max = 150) String assetName,
        @NotBlank @Size(max = 1000) String description,
        @NotEmpty Set<@NotBlank @Size(max = 50) String> categories,
        @NotNull Long ownerId) {
}
