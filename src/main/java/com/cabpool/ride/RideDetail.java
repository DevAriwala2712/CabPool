package com.cabpool.ride;
import java.util.List;
public record RideDetail(RideSummary ride,List<Passenger> passengers) {
    public String status() { return ride.status(); }
}
