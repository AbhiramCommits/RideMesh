package com.ridemesh.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.UUID;

public interface RideRequestRepository extends JpaRepository<RideRequest, UUID> {
}
