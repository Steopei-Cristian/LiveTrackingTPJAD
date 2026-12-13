package com.livetracking.fleet.driver;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "drivers")
public class Driver {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false, unique = true)
    private UUID userId;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false, length = 50)
    private String phone;

    @Column(name = "licence_no", nullable = false, length = 50)
    private String licenceNo;

    protected Driver() {}

    public Driver(UUID id, UUID userId, String name, String phone, String licenceNo) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.userId = Objects.requireNonNull(userId, "userId must not be null");
        this.name = Objects.requireNonNull(name, "name must not be null").trim();
        this.phone = Objects.requireNonNull(phone, "phone must not be null").trim();
        this.licenceNo = Objects.requireNonNull(licenceNo, "licenceNo must not be null").trim();
    }

    public void update(String name, String phone, String licenceNo) {
        this.name = Objects.requireNonNull(name, "name must not be null").trim();
        this.phone = Objects.requireNonNull(phone, "phone must not be null").trim();
        this.licenceNo = Objects.requireNonNull(licenceNo, "licenceNo must not be null").trim();
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getName() {
        return name;
    }

    public String getPhone() {
        return phone;
    }

    public String getLicenceNo() {
        return licenceNo;
    }
}
