package com.livetracking.fleet.vehicle;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "vehicles")
public class Vehicle {

    @Id
    private UUID id;

    @Column(nullable = false, unique = true, length = 20)
    private String plate;

    @Column(nullable = false, length = 100)
    private String model;

    @Column(name = "depot_lat", nullable = false)
    private double depotLat;

    @Column(name = "depot_lon", nullable = false)
    private double depotLon;

    protected Vehicle() {}

    public Vehicle(UUID id, String plate, String model, double depotLat, double depotLon) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.plate = normalizePlate(Objects.requireNonNull(plate, "plate must not be null"));
        this.model = Objects.requireNonNull(model, "model must not be null").trim();
        this.depotLat = depotLat;
        this.depotLon = depotLon;
    }

    public static String normalizePlate(String plate) {
        return plate.trim().toUpperCase(Locale.ROOT);
    }

    public void update(String plate, String model, double depotLat, double depotLon) {
        this.plate = normalizePlate(Objects.requireNonNull(plate, "plate must not be null"));
        this.model = Objects.requireNonNull(model, "model must not be null").trim();
        this.depotLat = depotLat;
        this.depotLon = depotLon;
    }

    public UUID getId() {
        return id;
    }

    public String getPlate() {
        return plate;
    }

    public String getModel() {
        return model;
    }

    public double getDepotLat() {
        return depotLat;
    }

    public double getDepotLon() {
        return depotLon;
    }
}
