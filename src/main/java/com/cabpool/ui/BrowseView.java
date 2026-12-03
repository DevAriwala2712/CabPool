package com.cabpool.ui;

import com.cabpool.ride.RideService;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.textfield.TextField;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.router.*;
import com.vaadin.flow.data.value.ValueChangeMode;
import jakarta.annotation.security.PermitAll;

import java.time.Clock;
import java.time.LocalDateTime;

@Route(value="",layout=MainLayout.class) @PageTitle("Find a ride · Cabpool") @PermitAll
public class BrowseView extends Div {
    private final Div results=Ui.div("ride-list");
    private final Span count=Ui.text("","muted");
    public BrowseView(RideService service, Clock clock) {
        setClassName("page browse-page");
        TextField from=new TextField("Leaving from");from.setPlaceholder("Campus, station or area");from.setClearButtonVisible(true);
        TextField to=new TextField("Going to");to.setPlaceholder("Where are you headed?");to.setClearButtonVisible(true);
        from.setValueChangeMode(ValueChangeMode.EAGER);
        to.setValueChangeMode(ValueChangeMode.EAGER);
        DatePicker date=new DatePicker("Travel date");date.setPlaceholder("Any upcoming date");date.setClearButtonVisible(true);
        Runnable search=()->{
            results.removeAll();var rides=service.search(from.getValue(),to.getValue(),date.getValue());count.setText(rides.size()+" upcoming ride"+(rides.size()==1?"":"s"));
            if(rides.isEmpty())results.add(Ui.empty("No rides on this route yet","Try another place or date, or offer a ride for others to join."));
            else {
                LocalDateTime now = LocalDateTime.now(clock);
                rides.forEach(ride -> results.add(new RideCard(ride, now)));
            }
        };
        Div searchBar=Ui.div("search-panel",from,to,date,Ui.primary("Find a ride",search));
        Div title=Ui.div("section-heading",new H2("Upcoming departures"),count);
        Div note=Ui.div("journey-note",Ui.div("journey-note-mark",new Span("÷")),Ui.div("journey-note-copy",new H3("How the fare is split"),
            new Paragraph("Passengers split the total fare. The organizer locks each share when they finalize the ride.")));
        add(Ui.header("SHARED CAB RIDES","Find a ride","Search by pickup, destination or travel date."),searchBar,title,results,note);
        search.run();
    }
}
