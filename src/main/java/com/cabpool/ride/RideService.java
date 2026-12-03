package com.cabpool.ride;

import com.cabpool.account.AccountService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class RideService {
    private final RideRepository repository;
    private final AccountService accounts;
    private final Clock clock;

    public RideService(RideRepository repository, AccountService accounts, Clock clock) {
        this.repository = repository;
        this.accounts = accounts;
        this.clock = clock;
    }

    public List<RideSummary> search(String from, String to, LocalDate date) {
        String pickup = from == null ? "" : from.trim().toLowerCase(Locale.ROOT);
        String destination = to == null ? "" : to.trim().toLowerCase(Locale.ROOT);
        return repository.upcoming(accounts.current().id(), LocalDateTime.now(clock)).stream()
                .filter(ride -> ride.pickup().toLowerCase(Locale.ROOT).contains(pickup))
                .filter(ride -> ride.destination().toLowerCase(Locale.ROOT).contains(destination))
                .filter(ride -> date == null || ride.departure().toLocalDate().equals(date))
                .toList();
    }

    public List<RideSummary> mine() {
        return repository.mine(accounts.current().id());
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public RideDetail detail(long id) {
        long viewerId = accounts.current().id();
        RideSummary ride = repository.get(id, viewerId);
        List<Passenger> passengers = repository.passengers(id);

        if (ride.status() == RideStatus.OPEN) {
            var shares = FareCalculator.split(
                    ride.totalFarePaise(), passengers.stream().map(Passenger::userId).toList());
            passengers = passengers.stream()
                    .map(passenger -> new Passenger(passenger.userId(), passenger.name(), shares.get(passenger.userId())))
                    .toList();
        }

        if (!ride.member() && ride.organizerId() != viewerId) {
            passengers = anonymize(passengers);
        }

        return new RideDetail(ride, passengers);
    }

    private List<Passenger> anonymize(List<Passenger> passengers) {
        var anonymized = new ArrayList<Passenger>();
        for (Passenger passenger : passengers) {
            String name = "Passenger " + (anonymized.size() + 1);
            anonymized.add(new Passenger(passenger.userId(), name, passenger.sharePaise()));
        }
        return List.copyOf(anonymized);
    }

    @Transactional
    public long create(CreateRide input) {
        long organizerId = accounts.current().id();
        if (input == null) {
            throw new IllegalArgumentException("Ride details are required.");
        }

        String pickup = requireText(input.pickup(), "Pickup", 160);
        String destination = requireText(input.destination(), "Destination", 160);
        if (pickup.equalsIgnoreCase(destination)) {
            throw new IllegalArgumentException("Choose different pickup and destination addresses.");
        }

        String cabLabel = requireText(input.cabLabel(), "Cab name", 60);
        String registration = input.registration();
        if (registration != null) {
            registration = registration.toUpperCase(Locale.ROOT);
        }
        registration = requireText(registration, "Registration", 30);

        if (input.departure() == null || !input.departure().isAfter(LocalDateTime.now(clock))) {
            throw new IllegalArgumentException("Choose a future departure.");
        }
        if (input.capacity() < 1 || input.capacity() > 6) {
            throw new IllegalArgumentException("Choose between 1 and 6 passenger seats.");
        }
        if (input.totalFarePaise() < 1 || input.totalFarePaise() > 100_000_000) {
            throw new IllegalArgumentException("Fare must be between ₹0.01 and ₹10,00,000.");
        }

        long cabId = repository.insertCab(cabLabel, registration, input.capacity());
        long rideId = repository.insertRide(
                organizerId, cabId, pickup, destination, input.departure(), input.totalFarePaise());
        repository.book(rideId, organizerId, LocalDateTime.now(clock));
        return rideId;
    }

    @Transactional
    public void join(long id) {
        long userId = accounts.current().id();
        RideSummary ride = lockAndGet(id, userId);
        requireOpen(ride);
        if (ride.member()) {
            throw new IllegalStateException("You already have a seat on this ride.");
        }
        if (!ride.hasAvailableSeats()) {
            throw new IllegalStateException("This ride is full. Please choose another departure.");
        }
        repository.book(id, userId, LocalDateTime.now(clock));
    }

    @Transactional
    public void cancelSeat(long id) {
        long userId = accounts.current().id();
        RideSummary ride = lockAndGet(id, userId);
        requireOpen(ride);
        if (!ride.member()) {
            throw new IllegalStateException("You have no active seat to cancel.");
        }
        repository.cancelSeat(id, userId);
    }

    @Transactional
    public void finalizeRide(long id) {
        RideSummary ride = ownedLocked(id);
        requireUnsettled(ride);
        List<Passenger> passengers = repository.passengers(id);
        if (passengers.isEmpty()) {
            throw new IllegalStateException("At least one passenger must join before finalizing.");
        }
        FareCalculator.split(ride.totalFarePaise(), passengers.stream().map(Passenger::userId).toList())
                .forEach((userId, share) -> repository.saveShare(id, userId, share));
        repository.changeStatus(id, RideStatus.FINALIZED);
    }

    @Transactional
    public void cancelTrip(long id) {
        RideSummary ride = ownedLocked(id);
        requireUnsettled(ride);
        repository.cancelAll(id);
        repository.changeStatus(id, RideStatus.CANCELLED);
    }

    @Transactional
    public void complete(long id) {
        RideSummary ride = ownedLocked(id);
        if (ride.status() != RideStatus.FINALIZED) {
            throw new IllegalStateException("Only a finalized ride can be completed.");
        }
        if (ride.departure().isAfter(LocalDateTime.now(clock))) {
            throw new IllegalStateException("You can mark a ride completed after its departure time.");
        }
        repository.changeStatus(id, RideStatus.COMPLETED);
    }

    private RideSummary ownedLocked(long id) {
        long userId = accounts.current().id();
        RideSummary ride = lockAndGet(id, userId);
        if (ride.organizerId() != userId) {
            throw new IllegalStateException("Only the organizer can manage this ride.");
        }
        return ride;
    }

    private RideSummary lockAndGet(long id, long userId) {
        repository.lock(id);
        return repository.get(id, userId);
    }

    private void requireUnsettled(RideSummary ride) {
        if (ride.status() != RideStatus.OPEN) {
            throw new IllegalStateException("This ride has already been finalized or cancelled.");
        }
    }

    private void requireOpen(RideSummary ride) {
        if (!ride.open(LocalDateTime.now(clock))) {
            throw new IllegalStateException("Booking has closed for this ride.");
        }
    }

    private String requireText(String value, String name, int max) {
        if (value == null || value.isBlank() || value.trim().length() > max) {
            throw new IllegalArgumentException(name + " must be between 1 and " + max + " characters.");
        }
        return value.trim();
    }
}
