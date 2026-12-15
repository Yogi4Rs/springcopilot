package com.star.springcopilot.repository;

import com.star.springcopilot.entities.Address;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AddressRepository extends JpaRepository<Address, Long> {
}
