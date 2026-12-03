package com.cabpool.ui;

import com.cabpool.ride.RideStatus;
import com.cabpool.ride.RideSummary;
import com.vaadin.flow.component.*;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.button.*;
import com.vaadin.flow.component.notification.*;
import com.vaadin.flow.component.icon.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

final class Ui {
    static final DateTimeFormatter DATE=DateTimeFormatter.ofPattern("EEE, d MMM");
    static final DateTimeFormatter TIME=DateTimeFormatter.ofPattern("HH:mm");
    private Ui() { }
    static String money(long paise) { return "₹"+BigDecimal.valueOf(paise,2).toPlainString(); }
    static Div div(String css, Component...children) { Div d=new Div(children); d.setClassName(css); return d; }
    static Span text(String value,String css) { Span s=new Span(value);s.setClassName(css);return s; }
    static Span rideStatusBadge(RideSummary ride, LocalDateTime now) {
        String label;
        if (ride.status() != RideStatus.OPEN) {
            label = ride.status().name().toLowerCase(Locale.ROOT);
        } else if (!ride.open(now)) {
            label = "Booking closed";
        } else {
            label = ride.hasAvailableSeats() ? "Open" : "Full";
        }
        return text(label, "status-badge " + label.toLowerCase(Locale.ROOT).replace(' ', '-'));
    }

    static Div header(String eyebrow,String title,String description) {
        H1 heading=new H1(title); return div("page-heading",text(eyebrow,"eyebrow"),heading,new Paragraph(description));
    }
    static Button primary(String label,Runnable action) {
        Button b=new Button(label,e->action.run());b.addThemeVariants(ButtonVariant.LUMO_PRIMARY);return b;
    }
    static Button quiet(String label,Runnable action) { return new Button(label,e->action.run()); }
    static Div empty(String title,String message) { return div("empty-state",VaadinIcon.SEARCH.create(),new H3(title),new Paragraph(message)); }
    static Div formFeedback() {
        Div feedback = div("form-feedback");
        feedback.getElement().setAttribute("role", "alert");
        return feedback;
    }
    static void error(RuntimeException error) {
        Notification note=Notification.show(error.getMessage(),5000,Notification.Position.TOP_CENTER);note.addThemeVariants(NotificationVariant.LUMO_ERROR);
    }
    static void success(String message) { Notification.show(message,3000,Notification.Position.BOTTOM_CENTER); }
    static Div brand() { return div("brand",VaadinIcon.TAXI.create(),text("cabpool","brand-name")); }
    static Div authStory() {
        Div stops=div("auth-route",text("CAMPUS GATE","route-label"),div("route-track"),text("YOUR NEXT STOP","route-label"));
        return div("auth-story",brand(),div("auth-story-copy",text("BETTER TOGETHER","eyebrow"),new H1("Same direction.\nShared journey."),
            new Paragraph("Find people going your way. Share a cab and split the fare fairly."),stops),text("A little planning. A better way to travel.","auth-footnote"));
    }
}
