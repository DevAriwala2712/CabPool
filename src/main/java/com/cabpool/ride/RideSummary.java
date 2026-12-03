package com.cabpool.ride;

import java.time.LocalDateTime;

public record RideSummary(
        long id, long organizerId, String organizer, String pickup, String destination,
        LocalDateTime departure, String cabLabel, String registration, int capacity,
        long totalFarePaise, RideStatus status, int occupied, boolean member, String myBookingStatus) {

    public boolean open(LocalDateTime now) {
        return status == RideStatus.OPEN && departure.isAfter(now);
    }

    public boolean hasAvailableSeats() {
        return occupied < capacity;
    }

    public boolean hasFinalFare() {
        return status == RideStatus.FINALIZED || status == RideStatus.COMPLETED;
    }
}
