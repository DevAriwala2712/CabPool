package com.cabpool.ui;
import com.cabpool.ride.RideService;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.router.*;
import jakarta.annotation.security.PermitAll;

import java.time.Clock;
import java.time.LocalDateTime;

@Route(value="my-rides",layout=MainLayout.class) @PageTitle("My rides · Cabpool") @PermitAll
public class MyRidesView extends Div {
    public MyRidesView(RideService service, Clock clock) {
        setClassName("page");add(Ui.header("YOUR TRAVEL BOOK","Every journey in one place.","Trips you've organized, seats you've booked, and your travel history."));
        var rides=service.mine();Div list=Ui.div("ride-list");
        if(rides.isEmpty()) list.add(Ui.empty("Your first shared journey is ahead","Find an upcoming ride or offer one of your own."));
        LocalDateTime now = LocalDateTime.now(clock);
        rides.forEach(r->{
            Div item=Ui.div("history-item",Ui.text(r.member()?"Seat booked":r.myBookingStatus().equals("CANCELLED")?"Your seat was cancelled":"You organized this ride","history-label"),new RideCard(r, now));list.add(item);
        });add(list);
    }
}
