package com.cabpool.ui;

import com.cabpool.ride.RideSummary;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.router.RouterLink;
import java.time.LocalDateTime;

final class RideCard extends Div {
    RideCard(RideSummary ride, LocalDateTime now) {
        setClassName("ride-card");
        Div date=Ui.div("ride-date",Ui.text(Ui.TIME.format(ride.departure()),"departure-time"),Ui.text(Ui.DATE.format(ride.departure()),"muted small"));
        Div route=Ui.div("ride-route",Ui.div("route-point",Ui.text("","stop-dot"),new Span(ride.pickup())),
            Ui.div("route-point",Ui.text("","stop-dot destination-dot"),new Span(ride.destination())));
        Div meta=Ui.div("ride-meta",Ui.text(ride.cabLabel(),"small"),Ui.text("Organized by "+ride.organizer(),"muted small"));
        Div seats = Ui.div("ride-seats", VaadinIcon.USERS.create(),
                Ui.text(ride.occupied() + " / " + ride.capacity() + " seats", "small"),
                Ui.rideStatusBadge(ride, now));
        Div price=Ui.div("ride-price",Ui.text(Ui.money(ride.totalFarePaise()),"fare-amount"),Ui.text("total cab fare","muted small"));
        RouterLink link=new RouterLink("View ride",RideView.class,ride.id());link.setClassName("ride-link");
        add(date,Ui.div("ride-main",route,meta),seats,price,link);
        if(ride.member()) addClassName("my-booked-ride");
    }
}
