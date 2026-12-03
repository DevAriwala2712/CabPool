package com.cabpool.ui;

import com.cabpool.account.AccountService;
import com.cabpool.ride.FareCalculator;
import com.cabpool.ride.Passenger;
import com.cabpool.ride.RideDetail;
import com.cabpool.ride.RideService;
import com.cabpool.ride.RideStatus;
import com.cabpool.ride.RideSummary;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H2;
import com.vaadin.flow.component.html.H3;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.router.BeforeEvent;
import com.vaadin.flow.router.HasUrlParameter;
import com.vaadin.flow.router.PageTitle;
import com.vaadin.flow.router.Route;
import com.vaadin.flow.router.RouterLink;
import jakarta.annotation.security.PermitAll;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;

@Route(value = "ride", layout = MainLayout.class)
@PageTitle("Ride details · Cabpool")
@PermitAll
public class RideView extends Div implements HasUrlParameter<Long> {
    private final RideService service;
    private final AccountService accounts;
    private final Clock clock;
    private long rideId;

    public RideView(RideService service, AccountService accounts, Clock clock) {
        this.service = service;
        this.accounts = accounts;
        this.clock = clock;
        setClassName("page");
    }

    @Override
    public void setParameter(BeforeEvent event, Long id) {
        rideId = id;
        render();
    }

    private void render() {
        removeAll();

        RideDetail detail;
        try {
            detail = service.detail(rideId);
        } catch (IllegalArgumentException error) {
            add(Ui.empty("Ride unavailable", error.getMessage()), new RouterLink("Find another ride", BrowseView.class));
            return;
        }

        RideSummary ride = detail.ride();
        long viewerId = accounts.current().id();
        LocalDateTime now = LocalDateTime.now(clock);

        String route = ride.pickup() + " to " + ride.destination();
        String departure = Ui.DATE.format(ride.departure()) + " at " + Ui.TIME.format(ride.departure());
        add(new RouterLink("All rides", BrowseView.class),
                Ui.header("JOURNEY DETAILS", route, departure + " · Organized by " + ride.organizer()));

        Div rideInfo = Ui.div("detail-main", buildRoute(ride), buildPassengerList(detail, viewerId, now));
        add(Ui.div("detail-layout", rideInfo, buildBookingPanel(detail, viewerId, now)));
    }

    private Div buildRoute(RideSummary ride) {
        Div stops = Ui.div("detail-route",
                routeStop("PICKUP", ride.pickup(), "stop-dot"),
                routeStop("DESTINATION", ride.destination(), "stop-dot destination-dot"));
        Div cab = Ui.div("cab-strip", new Span(ride.cabLabel() + " · " + ride.registration()),
                Ui.text(ride.capacity() + " passenger seats", "muted"));
        return Ui.div("form-panel", stops, cab);
    }

    private Div routeStop(String label, String address, String dotStyle) {
        return Ui.div("route-point", Ui.text("", dotStyle),
                Ui.div("", Ui.text(label, "eyebrow"), new H3(address)));
    }

    private Div buildPassengerList(RideDetail detail, long viewerId, LocalDateTime now) {
        RideSummary ride = detail.ride();
        Div people = Ui.div("passenger-list");
        for (Passenger passenger : detail.passengers()) {
            String name = passenger.name() + (passenger.userId() == viewerId ? " (you)" : "");
            Div person = Ui.div("passenger-person",
                    Ui.text(passenger.name().substring(0, 1).toUpperCase(), "avatar"), new Span(name));
            people.add(Ui.div("passenger-row", person,
                    Ui.text(Ui.money(passenger.sharePaise()), "passenger-fare")));
        }

        int count = detail.passengers().size();
        if (count == 0) {
            people.add(new Paragraph(ride.open(now)
                    ? "No passengers yet. You can book the first seat."
                    : "There are no active bookings for this ride."));
        }

        String passengerCount = count + (count == 1 ? " passenger" : " passengers");
        Div heading = Ui.div("section-heading", new H2("Who's sharing"), Ui.text(passengerCount, "muted"));
        return Ui.div("form-panel", heading, new Paragraph(passengerNotice(ride, now)), people);
    }

    private String passengerNotice(RideSummary ride, LocalDateTime now) {
        if (ride.hasFinalFare()) {
            return "Final shares";
        }
        if (ride.open(now)) {
            return "Estimated shares update as passengers join or leave.";
        }
        if (ride.status() == RideStatus.OPEN) {
            return "Booking has closed. The organizer can finalize existing shares.";
        }
        return "This ride was cancelled.";
    }

    private Div buildBookingPanel(RideDetail detail, long viewerId, LocalDateTime now) {
        RideSummary ride = detail.ride();
        boolean bookingOpen = ride.open(now);
        boolean canJoin = bookingOpen && ride.hasAvailableSeats() && !ride.member();
        Div panel = Ui.div("booking-panel", Ui.rideStatusBadge(ride, now), new H2("Your seat, your share"));

        if (ride.member()) {
            long share = detail.passengers().stream()
                    .filter(passenger -> passenger.userId() == viewerId)
                    .findFirst().orElseThrow().sharePaise();
            String label = ride.hasFinalFare() ? "Your final share" : "Your current estimated share";
            panel.add(Ui.text(Ui.money(share), "booking-price"), Ui.text(label, "muted"));
        } else if (canJoin) {
            var passengerIds = new ArrayList<>(detail.passengers().stream().map(Passenger::userId).toList());
            passengerIds.add(viewerId);
            long estimate = FareCalculator.split(ride.totalFarePaise(), passengerIds).get(viewerId);
            panel.add(Ui.text(Ui.money(estimate), "booking-price"),
                    Ui.text("Estimated share after you join", "muted"));
        }

        panel.add(Ui.div("fare-facts",
                Ui.div("fact-row", new Span("Total cab fare"), new Span(Ui.money(ride.totalFarePaise()))),
                Ui.div("fact-row", new Span("Seats booked"), new Span(ride.occupied() + " of " + ride.capacity()))));

        if (bookingOpen && ride.member()) {
            panel.add(Ui.quiet("Cancel my seat", () -> confirm(
                    "Cancel your seat?",
                    "Your seat will become available and the remaining passengers' shares will change.",
                    "Cancel seat", () -> service.cancelSeat(ride.id()))));
        } else if (canJoin) {
            panel.add(Ui.primary("Join this ride", () -> act(() -> service.join(ride.id()), "Your seat is booked.")));
        } else {
            panel.add(new Paragraph(bookingOpen
                    ? "All seats are taken. Browse another ride for an available seat."
                    : "This ride is closed to new bookings and seat changes."));
        }

        if (ride.status() == RideStatus.OPEN) {
            panel.add(Ui.quiet("Refresh availability", this::render));
        }
        if (ride.organizerId() == viewerId) {
            panel.add(buildOrganizerActions(ride, now));
        }
        return panel;
    }

    private Div buildOrganizerActions(RideSummary ride, LocalDateTime now) {
        Div actions = Ui.div("organizer-panel", new H3("Organizer controls"));
        if (ride.status() == RideStatus.OPEN) {
            var finalize = Ui.primary("Finalize ride", () -> confirm(
                    "Finalize this ride?", "Lock the passenger list and each person's fare. Seat changes will no longer be allowed.",
                    "Finalize ride", () -> service.finalizeRide(ride.id())));
            finalize.setEnabled(ride.occupied() > 0);
            actions.add(finalize, Ui.quiet("Cancel entire ride", () -> confirm(
                    "Cancel this ride?", "All booked seats will be cancelled. Passengers will see the cancelled trip in their history.",
                    "Cancel ride", () -> service.cancelTrip(ride.id()))));
        } else if (ride.status() == RideStatus.FINALIZED && ride.departure().isAfter(now)) {
            actions.add(new Paragraph("You can mark this ride completed after its departure time."));
        } else if (ride.status() == RideStatus.FINALIZED) {
            actions.add(Ui.primary("Mark completed", () -> confirm(
                    "Has the journey finished?", "Keep the final fares and move this ride to completed history.",
                    "Complete ride", () -> service.complete(ride.id()))));
        } else {
            actions.add(new Paragraph("No further organizer actions are available."));
        }
        return actions;
    }

    private void act(Runnable action, String message) {
        try {
            action.run();
            Ui.success(message);
        } catch (IllegalArgumentException | IllegalStateException error) {
            Ui.error(error);
        }
        render();
    }

    private void confirm(String title, String description, String label, Runnable action) {
        new ConfirmDialog(title, description, label, event -> act(action, "Ride updated."),
                "Keep ride", event -> {}).open();
    }
}
