package com.star.springcopilot.dto;

import com.star.springcopilot.entities.Address;

public record AddressDto(String doorNumber, String place, String city) {

    public static AddressDto from(Address address) {
        return address == null ? null : new AddressDto(address.getDoorNumber(), address.getPlace(), address.getCity());
    }
}
