package com.star.springcopilot.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * A student to add.
 *
 * @param className an existing class, e.g. 9A
 * @param address   optional
 */
public record NewStudent(@NotBlank @Size(max = 50) String firstName,
                         @NotBlank @Size(max = 50) String lastName,
                         @NotBlank String className,
                         @Valid AddressDto address) {
}
