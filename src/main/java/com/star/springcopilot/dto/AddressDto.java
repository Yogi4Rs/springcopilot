package com.star.springcopilot.dto;

import com.star.springcopilot.entities.Address;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AddressDto(@NotBlank @Size(max = 20) String doorNumber,
                         @NotBlank @Size(max = 100) String place,
                         @NotBlank @Size(max = 100) String city) {

    public static AddressDto from(Address address) {
        return address == null ? null : new AddressDto(address.getDoorNumber(), address.getPlace(), address.getCity());
    }

    /** A new, unsaved address, or null when none was given. */
    public static Address toEntity(AddressDto dto) {
        return dto == null ? null : new Address(null, dto.doorNumber(), dto.place(), dto.city());
    }
}
