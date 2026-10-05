package com.ridemesh.trip;

import com.ridemesh.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class TripStateMachine {

    private final TripEventRepository tripEventRepository;
    private final RideRequestRepository rideRequestRepository;

    public TripStateMachine(TripEventRepository tripEventRepository, RideRequestRepository rideRequestRepository) {
        this.tripEventRepository = tripEventRepository;
        this.rideRequestRepository = rideRequestRepository;
    }

    @Transactional
    public TripEvent transition(UUID tripId, TripState toState, String idempotencyKey) {
        if (idempotencyKey != null) {
            Optional<TripEvent> existing = tripEventRepository.findByIdempotencyKey(idempotencyKey);
            if (existing.isPresent()) {
                return existing.get();
            }
        }

        RideRequest request = rideRequestRepository.findById(tripId)
                .orElseThrow(() -> new IllegalArgumentException("Trip not found: " + tripId));

        TripState currentState = TripState.valueOf(request.getState());
        validateTransition(currentState, toState);

        String fromStateStr = request.getState();
        request.setState(toState.name());
        rideRequestRepository.save(request);

        TripEvent event = new TripEvent();
        event.setTripId(tripId);
        event.setFromState(fromStateStr);
        event.setToState(toState.name());
        event.setIdempotencyKey(idempotencyKey);
        event.setCreatedAt(Instant.now());

        return tripEventRepository.save(event);
    }

    private void validateTransition(TripState from, TripState to) {
        boolean valid = switch (from) {
            case REQUESTED -> to == TripState.MATCHED || to == TripState.CANCELLED;
            case MATCHED -> to == TripState.EN_ROUTE || to == TripState.CANCELLED;
            case EN_ROUTE -> to == TripState.COMPLETE || to == TripState.CANCELLED;
            case COMPLETE, CANCELLED -> false;
        };

        if (!valid) {
            throw new IllegalTransitionException("Illegal transition from " + from + " to " + to);
        }
    }
}
