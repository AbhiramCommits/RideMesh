package com.ridemesh.domain;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;
import java.util.UUID;

public interface TripEventRepository extends JpaRepository<TripEvent, Long> {
    Optional<TripEvent> findByIdempotencyKey(String idempotencyKey);
}
