package com.livetracking.fleet.availability;

import java.util.Set;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnMissingBean(Availability.class)
public class NoRidesAvailability implements Availability {

    @Override
    public Set<UUID> busyVehicleIds() {
        return Set.of();
    }

    @Override
    public Set<UUID> busyDriverIds() {
        return Set.of();
    }
}
