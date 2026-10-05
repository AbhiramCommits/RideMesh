package com.ridemesh.api;

import com.ridemesh.domain.*;
import com.ridemesh.matching.MatchingService;
import com.ridemesh.trip.TripStateMachine;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api")
public class RideController {

    private final RideRequestRepository rideRequestRepository;
    private final DriverRepository driverRepository;
    private final MatchingService matchingService;
    private final TripStateMachine tripStateMachine;
    private final SimpMessagingTemplate messagingTemplate;

    private final GeometryFactory gf = new GeometryFactory(new PrecisionModel(), 4326);

    public RideController(
            RideRequestRepository rideRequestRepository,
            DriverRepository driverRepository,
            MatchingService matchingService,
            TripStateMachine tripStateMachine,
            SimpMessagingTemplate messagingTemplate) {
        this.rideRequestRepository = rideRequestRepository;
        this.driverRepository = driverRepository;
        this.matchingService = matchingService;
        this.tripStateMachine = tripStateMachine;
        this.messagingTemplate = messagingTemplate;
    }

    @PostMapping("/rides")
    public ResponseEntity<RideResponse> createRide(@Valid @RequestBody RideRequestDto dto) {
        UUID tripId = UUID.randomUUID();
        RideRequest req = new RideRequest();
        req.setId(tripId);
        req.setRiderId(dto.riderId());
        req.setPickup(gf.createPoint(new Coordinate(dto.pickupLon(), dto.pickupLat())));
        req.setDropoff(gf.createPoint(new Coordinate(dto.dropoffLon(), dto.dropoffLat())));
        req.setVehicleClass(dto.vehicleClass());
        req.setState(TripState.REQUESTED.name());
        req.setRequestedAt(Instant.now());
        rideRequestRepository.save(req);

        UUID matchedDriverId = matchingService.match(req);
        if (matchedDriverId != null) {
            req.setAssignedDriverId(matchedDriverId);
            rideRequestRepository.save(req);
            tripStateMachine.transition(tripId, TripState.MATCHED, "match-" + tripId);

            messagingTemplate.convertAndSend("/topic/trips/" + tripId, Map.of(
                "tripId", tripId,
                "state", TripState.MATCHED.name(),
                "driverId", matchedDriverId
            ));
        }

        Driver driver = matchedDriverId != null ? driverRepository.findById(matchedDriverId).orElse(null) : null;
        return ResponseEntity.status(HttpStatus.CREATED).body(new RideResponse(
            tripId, dto.riderId(), req.getState(), matchedDriverId, driver
        ));
    }

    @PostMapping("/rides/{id}/transitions")
    public ResponseEntity<TripEvent> transitionRide(
            @PathVariable UUID id,
            @Valid @RequestBody TransitionDto dto) {
        TripState targetState = TripState.valueOf(dto.toState());
        TripEvent event = tripStateMachine.transition(id, targetState, dto.idempotencyKey());

        messagingTemplate.convertAndSend("/topic/trips/" + id, Map.of(
            "tripId", id,
            "state", dto.toState()
        ));

        return ResponseEntity.ok(event);
    }

    @GetMapping("/rides/{id}")
    public ResponseEntity<RideRequest> getRide(@PathVariable UUID id) {
        return rideRequestRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/drivers/{id}/status")
    public ResponseEntity<Driver> updateDriverStatus(@PathVariable UUID id, @RequestBody DriverStatusDto dto) {
        Driver driver = driverRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("Driver not found"));
        driver.setStatus(dto.status());
        driverRepository.save(driver);
        return ResponseEntity.ok(driver);
    }
}

record RideRequestDto(
    @NotNull UUID riderId,
    double pickupLat,
    double pickupLon,
    double dropoffLat,
    double dropoffLon,
    @NotNull String vehicleClass
) {}

record RideResponse(
    UUID tripId,
    UUID riderId,
    String state,
    UUID assignedDriverId,
    Driver driver
) {}

record TransitionDto(
    @NotNull String toState,
    String idempotencyKey
) {}

record DriverStatusDto(
    @NotNull String status
) {}
