package com.cabpool.ride;
import java.time.LocalDateTime;
public record RideSummary(long id,long organizerId,String organizer,String pickup,String destination,
    LocalDateTime departure,String cabLabel,String registration,int capacity,long totalFarePaise,
    String status,int occupied,boolean member,String myBookingStatus) {
    public boolean open(LocalDateTime now) { return status.equals("OPEN") && departure.isAfter(now); }
}
