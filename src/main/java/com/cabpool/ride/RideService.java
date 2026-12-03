package com.cabpool.ride;

import com.cabpool.account.AccountService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.*;
import java.util.*;

@Service
public class RideService {
    private final RideRepository repository;
    private final AccountService accounts;
    private final Clock clock;
    public RideService(RideRepository repository,AccountService accounts,Clock clock) { this.repository=repository;this.accounts=accounts;this.clock=clock; }
    public List<RideSummary> search(String from,String to,LocalDate date) {
        String pickup=from==null?"":from.trim().toLowerCase(Locale.ROOT), destination=to==null?"":to.trim().toLowerCase(Locale.ROOT);
        return repository.upcoming(accounts.current().id(),LocalDateTime.now(clock)).stream()
            .filter(r->r.pickup().toLowerCase(Locale.ROOT).contains(pickup) && r.destination().toLowerCase(Locale.ROOT).contains(destination))
            .filter(r->date==null || r.departure().toLocalDate().equals(date)).toList();
    }
    public List<RideSummary> mine() { return repository.mine(accounts.current().id()); }
    @Transactional(readOnly=true, isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public RideDetail detail(long id) {
        long viewerId = accounts.current().id();
        var ride = repository.get(id, viewerId);
        var passengers = repository.passengers(id);
        if(ride.status().equals("OPEN")) {
            var shares=FareCalculator.split(ride.totalFarePaise(),passengers.stream().map(Passenger::userId).toList());
            passengers=passengers.stream().map(p->new Passenger(p.userId(),p.name(),shares.get(p.userId()))).toList();
        }
        if (!ride.member() && ride.organizerId() != viewerId) {
            var anonymized = new ArrayList<Passenger>();
            for (int i = 0; i < passengers.size(); i++) {
                Passenger p = passengers.get(i);
                anonymized.add(new Passenger(p.userId(), "Passenger " + (i + 1), p.sharePaise()));
            }
            passengers = List.copyOf(anonymized);
        }
        return new RideDetail(ride, passengers);
    }
    @Transactional public long create(CreateRide input) {
        long owner=accounts.current().id(); if(input==null) throw new IllegalArgumentException("Ride details are required.");
        String from=text(input.pickup(),"Pickup",160),to=text(input.destination(),"Destination",160);
        if(from.equalsIgnoreCase(to)) throw new IllegalArgumentException("Choose different pickup and destination addresses.");
        String cab=text(input.cabLabel(),"Cab name",60),registration=text(input.registration() == null ? null : input.registration().toUpperCase(Locale.ROOT),"Registration",30);
        if(input.departure()==null || !input.departure().isAfter(LocalDateTime.now(clock))) throw new IllegalArgumentException("Choose a future departure.");
        if(input.capacity()<1 || input.capacity()>6) throw new IllegalArgumentException("Choose between 1 and 6 passenger seats.");
        if(input.totalFarePaise()<1 || input.totalFarePaise()>100000000) throw new IllegalArgumentException("Fare must be between ₹0.01 and ₹10,00,000.");
        long cabId=repository.insert("insert into cabs(label,registration,capacity) values(?,?,?)",cab,registration,input.capacity());
        long id=repository.insert("insert into rides(organizer_id,cab_id,pickup,destination,departure,total_fare_paise) values(?,?,?,?,?,?)",owner,cabId,from,to,input.departure(),input.totalFarePaise());
        repository.book(id,owner,LocalDateTime.now(clock)); return id;
    }
    @Transactional public void join(long id) {
        long user=accounts.current().id(); repository.lock(id); var ride=repository.get(id,user); requireOpen(ride);
        if(ride.member()) throw new IllegalStateException("You already have a seat on this ride.");
        if(ride.occupied()>=ride.capacity()) throw new IllegalStateException("This ride is full. Please choose another departure.");
        repository.book(id,user,LocalDateTime.now(clock));
    }
    @Transactional public void cancelSeat(long id) {
        long user=accounts.current().id(); repository.lock(id); var ride=repository.get(id,user); requireOpen(ride);
        if(!ride.member()) throw new IllegalStateException("You have no active seat to cancel.");
        repository.cancelSeat(id,user);
    }
    @Transactional public void finalizeRide(long id) {
        var ride=ownedLocked(id);
        requireUnsettled(ride);
        var passengers=repository.passengers(id);
        if(passengers.isEmpty()) throw new IllegalStateException("At least one passenger must join before finalizing.");
        FareCalculator.split(ride.totalFarePaise(),passengers.stream().map(Passenger::userId).toList())
            .forEach((user,share)->repository.saveShare(id,user,share));
        repository.changeStatus(id,"FINALIZED");
    }
    @Transactional public void cancelTrip(long id) {
        var ride=ownedLocked(id);
        requireUnsettled(ride);
        repository.cancelAll(id); repository.changeStatus(id,"CANCELLED");
    }
    @Transactional public void complete(long id) {
        var ride=ownedLocked(id);
        if(!ride.status().equals("FINALIZED")) throw new IllegalStateException("Only a finalized ride can be completed.");
        if (ride.departure().isAfter(LocalDateTime.now(clock))) {
            throw new IllegalStateException("You can mark a ride completed after its departure time.");
        }
        repository.changeStatus(id,"COMPLETED");
    }
    private RideSummary ownedLocked(long id) {
        long user=accounts.current().id(); repository.lock(id); var ride=repository.get(id,user);
        if(ride.organizerId()!=user) throw new IllegalStateException("Only the organizer can manage this ride."); return ride;
    }
    private void requireUnsettled(RideSummary ride) {
        if (!ride.status().equals("OPEN")) {
            throw new IllegalStateException("This ride has already been finalized or cancelled.");
        }
    }
    private void requireOpen(RideSummary ride) {
        if(!ride.open(LocalDateTime.now(clock))) throw new IllegalStateException("Booking has closed for this ride.");
    }
    private String text(String value,String name,int max) {
        if(value==null || value.isBlank() || value.trim().length()>max) throw new IllegalArgumentException(name+" must be between 1 and "+max+" characters."); return value.trim();
    }
}
