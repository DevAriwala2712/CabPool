package com.cabpool.ui;

import com.cabpool.account.AccountService;
import com.cabpool.ride.*;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.confirmdialog.ConfirmDialog;
import com.vaadin.flow.router.*;
import jakarta.annotation.security.PermitAll;
import java.time.LocalDateTime;
import java.util.ArrayList;

@Route(value="ride",layout=MainLayout.class) @PageTitle("Ride details · Cabpool") @PermitAll
public class RideView extends Div implements HasUrlParameter<Long> {
    private final RideService service;
    private final AccountService accounts;
    private long rideId;
    public RideView(RideService service,AccountService accounts) {this.service=service;this.accounts=accounts;setClassName("page");}
    @Override public void setParameter(BeforeEvent event,Long id) {rideId=id;render();}
    private void render() {
        removeAll();
        try {
            var detail=service.detail(rideId);var ride=detail.ride();long me=accounts.current().id();
            boolean open=ride.open(LocalDateTime.now()),owner=ride.organizerId()==me;
            boolean unsettled = ride.status().equals("OPEN");
            add(new RouterLink("All rides",BrowseView.class),Ui.header("JOURNEY DETAILS",ride.pickup()+" to "+ride.destination(),
                Ui.DATE.format(ride.departure())+" at "+Ui.TIME.format(ride.departure())+" · Organized by "+ride.organizer()));
            String status = ride.status().toLowerCase(java.util.Locale.ROOT);
            if (unsettled) {
                status = !open ? "Booking closed" : ride.occupied() == ride.capacity() ? "Full" : "Open";
            }
            Div route=Ui.div("detail-route",Ui.div("route-point",Ui.text("","stop-dot"),Ui.div("",Ui.text("PICKUP","eyebrow"),new H3(ride.pickup()))),
                Ui.div("route-point",Ui.text("","stop-dot destination-dot"),Ui.div("",Ui.text("DESTINATION","eyebrow"),new H3(ride.destination()))));
            Div people=Ui.div("passenger-list");
            boolean finalFare=ride.status().equals("FINALIZED")||ride.status().equals("COMPLETED");
            detail.passengers().forEach(p->people.add(Ui.div("passenger-row",Ui.div("passenger-person",Ui.text(p.name().substring(0,1).toUpperCase(),"avatar"),new Span(p.name()+(p.userId()==me?" (you)":""))),Ui.text(Ui.money(p.sharePaise()),"passenger-fare"))));
            if(detail.passengers().isEmpty()) people.add(new Paragraph(open ? "No passengers yet. You can book the first seat." : "There are no active bookings for this ride."));
            Div left=Ui.div("detail-main",Ui.div("form-panel",route,Ui.div("cab-strip",new Span(ride.cabLabel()+" · "+ride.registration()),Ui.text(ride.capacity()+" passenger seats","muted"))),
                Ui.div("form-panel",Ui.div("section-heading",new H2("Who's sharing"),Ui.text(detail.passengers().size() + (detail.passengers().size() == 1 ? " passenger" : " passengers"),"muted")),
                    new Paragraph(finalFare ? "Final shares" : open ? "Estimated shares update as passengers join or leave." : unsettled ? "Booking has closed. The organizer can finalize existing shares." : "This ride was cancelled."),people));
            Div booking=Ui.div("booking-panel",Ui.text(status, "status-badge " + status.toLowerCase(java.util.Locale.ROOT).replace(' ', '-')),new H2("Your seat, your share"));
            if(ride.member()) {
                long share=detail.passengers().stream().filter(p->p.userId()==me).findFirst().orElseThrow().sharePaise();
                booking.add(Ui.text(Ui.money(share),"booking-price"),Ui.text(finalFare?"Your final share":"Your current estimated share","muted"));
            } else if(open && ride.occupied()<ride.capacity()) {
                var ids=new ArrayList<>(detail.passengers().stream().map(Passenger::userId).toList());ids.add(me);
                booking.add(Ui.text(Ui.money(FareCalculator.split(ride.totalFarePaise(),ids).get(me)),"booking-price"),Ui.text("Estimated share after you join","muted"));
            }
            booking.add(Ui.div("fare-facts",Ui.div("fact-row",new Span("Total cab fare"),new Span(Ui.money(ride.totalFarePaise()))),
                Ui.div("fact-row",new Span("Seats booked"),new Span(ride.occupied()+" of "+ride.capacity()))));
            if(open && ride.member()) booking.add(Ui.quiet("Cancel my seat",()->confirm("Cancel your seat?","Your seat will become available and the remaining passengers' shares will change.","Cancel seat",()->service.cancelSeat(rideId))));
            else if(open && ride.occupied()<ride.capacity())booking.add(Ui.primary("Join this ride",()->act(()->service.join(rideId),"Your seat is booked.")));
            else booking.add(new Paragraph(open?"All seats are taken. Browse another ride for an available seat.":"This ride is closed to new bookings and seat changes."));
            if (unsettled) booking.add(Ui.quiet("Refresh availability", this::render));
            if(owner) {
                Div manage=Ui.div("organizer-panel",new H3("Organizer controls"));
                if(unsettled) {
                    var finalize=Ui.primary("Finalize ride",()->confirm("Finalize this ride?","Lock the passenger list and each person's fare. Seat changes will no longer be allowed.","Finalize ride",()->service.finalizeRide(rideId)));
                    finalize.setEnabled(ride.occupied()>0);manage.add(finalize,Ui.quiet("Cancel entire ride",()->confirm("Cancel this ride?","All booked seats will be cancelled. Passengers will see the cancelled trip in their history.","Cancel ride",()->service.cancelTrip(rideId))));
                } else if(ride.status().equals("FINALIZED") && !ride.departure().isAfter(LocalDateTime.now()))manage.add(Ui.primary("Mark completed",()->confirm("Has the journey finished?","Keep the final fares and move this ride to completed history.","Complete ride",()->service.complete(rideId))));
                else if (ride.status().equals("FINALIZED")) manage.add(new Paragraph("You can mark this ride completed after its departure time."));
                else manage.add(new Paragraph("No further organizer actions are available."));
                booking.add(manage);
            }
            add(Ui.div("detail-layout",left,booking));
        } catch(IllegalArgumentException e){add(Ui.empty("Ride unavailable",e.getMessage()),new RouterLink("Find another ride",BrowseView.class));}
    }
    private void act(Runnable action,String message) {
        try {action.run();Ui.success(message);}catch(IllegalArgumentException | IllegalStateException e){Ui.error(e);}render();
    }
    private void confirm(String title,String description,String label,Runnable action) {
        ConfirmDialog dialog=new ConfirmDialog(title,description,label,e->act(action,"Ride updated."),"Keep ride",e->{});dialog.open();
    }
}
