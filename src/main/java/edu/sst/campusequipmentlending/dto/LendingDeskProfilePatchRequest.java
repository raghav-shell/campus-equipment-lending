package edu.sst.campusequipmentlending.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Set;

/** A field that is omitted or explicitly null is left unchanged. A supplied value must be valid. */
public record LendingDeskProfilePatchRequest(
        @Pattern(regexp = NOT_BLANK, message = "must not be blank") @Size(max = 150) String deskName,
        @Pattern(regexp = NOT_BLANK, message = "must not be blank") @Email @Size(max = 254) String email,
        @Pattern(regexp = NOT_BLANK, message = "must not be blank") @Size(max = 1000) String equipmentSummary,
        @Size(min = 1, message = "must not be empty") Set<@NotBlank @Size(max = 50) String> supportedCategories) {

    private static final String NOT_BLANK = "(?s).*\\S.*";
}
