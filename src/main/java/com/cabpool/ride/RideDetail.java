package com.cabpool.ride;

import java.util.List;

public record RideDetail(RideSummary ride, List<Passenger> passengers) {}
