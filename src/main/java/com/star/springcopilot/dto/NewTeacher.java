package com.star.springcopilot.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * A teacher to add.
 *
 * @param subject Mathematics, Science or English
 * @param address optional
 */
public record NewTeacher(@NotBlank @Size(max = 50) String firstName,
                         @NotBlank @Size(max = 50) String lastName,
                         @NotBlank String subject,
                         @Valid AddressDto address) {
}
