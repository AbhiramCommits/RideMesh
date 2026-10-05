package com.ridemesh.domain;

import jakarta.persistence.*;
import org.locationtech.jts.geom.Point;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ride_requests")
public class RideRequest {

    @Id
    private UUID id;

    @Column(name = "rider_id", nullable = false)
    private UUID riderId;

    @Column(nullable = false, columnDefinition = "geography(Point,4326)")
    private Point pickup;

    @Column(nullable = false, columnDefinition = "geography(Point,4326)")
    private Point dropoff;

    @Column(name = "vehicle_class", nullable = false)
    private String vehicleClass;

    @Column(nullable = false)
    private String state;

    @Column(name = "assigned_driver_id")
    private UUID assignedDriverId;

    @Column(name = "requested_at", nullable = false)
    private Instant requestedAt;

    @Version
    private Long version;

    public RideRequest() {}

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }

    public UUID getRiderId() { return riderId; }
    public void setRiderId(UUID riderId) { this.riderId = riderId; }

    public Point getPickup() { return pickup; }
    public void setPickup(Point pickup) { this.pickup = pickup; }

    public Point getDropoff() { return dropoff; }
    public void setDropoff(Point dropoff) { this.dropoff = dropoff; }

    public String getVehicleClass() { return vehicleClass; }
    public void setVehicleClass(String vehicleClass) { this.vehicleClass = vehicleClass; }

    public String getState() { return state; }
    public void setState(String state) { this.state = state; }

    public UUID getAssignedDriverId() { return assignedDriverId; }
    public void setAssignedDriverId(UUID assignedDriverId) { this.assignedDriverId = assignedDriverId; }

    public Instant getRequestedAt() { return requestedAt; }
    public void setRequestedAt(Instant requestedAt) { this.requestedAt = requestedAt; }

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
}
