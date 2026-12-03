package com.cabpool.ride;
import java.time.LocalDateTime;
public record CreateRide(String pickup, String destination, LocalDateTime departure,
                         String cabLabel, String registration, int capacity, long totalFarePaise) { }
