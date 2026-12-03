package com.cabpool.ui;

import com.cabpool.ride.*;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.HasValue;
import com.vaadin.flow.component.textfield.*;
import com.vaadin.flow.component.datepicker.DatePicker;
import com.vaadin.flow.component.timepicker.TimePicker;
import com.vaadin.flow.router.*;
import com.vaadin.flow.data.value.ValueChangeMode;
import jakarta.annotation.security.PermitAll;
import java.time.*;
import java.math.BigDecimal;

@Route(value="offer",layout=MainLayout.class) @PageTitle("Offer a ride · Cabpool") @PermitAll
public class OfferView extends Div {
    public OfferView(RideService service) {
        setClassName("page offer-page");
        TextField from=new TextField("Pickup address"),to=new TextField("Destination address");
        from.setMaxLength(160);to.setMaxLength(160);from.setPlaceholder("e.g. Campus Main Gate");to.setPlaceholder("e.g. Central Railway Station");
        DatePicker date=new DatePicker("Departure date",LocalDate.now().plusDays(1));date.setMin(LocalDate.now());
        TimePicker time=new TimePicker("Departure time",LocalTime.of(9,0));time.setStep(Duration.ofMinutes(15));
        TextField cab=new TextField("Cab name"),registration=new TextField("Vehicle registration");cab.setMaxLength(60);registration.setMaxLength(30);
        cab.setPlaceholder("e.g. Swift Dzire");registration.setPlaceholder("e.g. KA 01 AB 1234");
        IntegerField capacity=new IntegerField("Passenger seats");capacity.setMin(1);capacity.setMax(6);capacity.setValue(4);capacity.setStepButtonsVisible(true);capacity.setHelperText("Include your seat; exclude the driver.");
        BigDecimalField fare=new BigDecimalField("Total cab fare (₹)");fare.setPlaceholder("600.00");fare.setHelperText("One fixed fare, shared by all passengers.");
        from.setValueChangeMode(ValueChangeMode.EAGER);
        to.setValueChangeMode(ValueChangeMode.EAGER);
        cab.setValueChangeMode(ValueChangeMode.EAGER);
        registration.setValueChangeMode(ValueChangeMode.EAGER);
        capacity.setValueChangeMode(ValueChangeMode.EAGER);
        fare.setValueChangeMode(ValueChangeMode.EAGER);
        Div form=Ui.div("form-panel",new H2("Plan the route"),Ui.div("form-grid",from,to,date,time),new H2("Cab & fare"),Ui.div("form-grid",cab,registration,capacity,fare));
        for (var field : java.util.List.<HasValue<?, ?>>of(from,to,date,time,cab,registration,capacity,fare)) {
            field.setRequiredIndicatorVisible(true);
        }
        Div feedback = Ui.formFeedback();
        var save=Ui.primary("Publish ride",()->{
            feedback.setText("");
            try {
                if(date.getValue()==null || time.getValue()==null || capacity.getValue()==null || fare.getValue()==null)
                    throw new IllegalArgumentException("Complete the departure, capacity and fare fields.");
                long paise;
                try {paise=fare.getValue().setScale(2,java.math.RoundingMode.UNNECESSARY).movePointRight(2).longValueExact();}
                catch(ArithmeticException e) {throw new IllegalArgumentException("Enter a fare with at most two decimal places, within the allowed range.");}
                long id=service.create(new CreateRide(from.getValue(),to.getValue(),LocalDateTime.of(date.getValue(),time.getValue()),cab.getValue(),registration.getValue(),capacity.getValue(),paise));
                Ui.success("Your ride is published. Your seat is included.");getUI().ifPresent(ui->ui.navigate(RideView.class,id));
            } catch(IllegalArgumentException | IllegalStateException e){feedback.setText(e.getMessage());}
        });
        form.add(feedback, Ui.div("form-actions",new Span("You'll be the organizer and first passenger."),save));
        add(Ui.header("MAKE ROOM FOR SOMEONE","A journey worth sharing.","Set the route, departure and total fare. Others can book the remaining seats."),
            Ui.div("offer-layout",form,Ui.div("help-panel",Ui.text("BEFORE YOU PUBLISH","eyebrow"),new H3("Keep it clear."),
                new Paragraph("Choose an easy-to-find pickup point. Everyone on this ride shares the same pickup and destination."),
                new H3("Keep it fair."),new Paragraph("The total fare stays fixed. Finalizing locks the passenger list and each person’s share."),
                new Paragraph("The cab details describe your arranged trip. Cabpool does not dispatch a vehicle."))));
    }
}
