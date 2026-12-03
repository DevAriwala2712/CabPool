package com.cabpool.ui;

import com.cabpool.account.AccountService;
import com.vaadin.flow.component.applayout.*;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.sidenav.*;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.spring.security.AuthenticationContext;
import com.vaadin.flow.router.RouterLink;

@jakarta.annotation.security.PermitAll
public class MainLayout extends AppLayout {
    public MainLayout(AccountService accounts,AuthenticationContext authentication) {
        setPrimarySection(Section.DRAWER);
        SideNav nav=new SideNav(); nav.getElement().setAttribute("aria-label","Main navigation");
        nav.addItem(new SideNavItem("Find a ride",BrowseView.class,VaadinIcon.SEARCH.create()),
            new SideNavItem("My rides",MyRidesView.class,VaadinIcon.CALENDAR.create()),
            new SideNavItem("Offer a ride",OfferView.class,VaadinIcon.PLUS_CIRCLE.create()),
            new SideNavItem("Account",AccountView.class,VaadinIcon.USER.create()));
        var account=accounts.current();
        Div footer=Ui.div("sidebar-footer",Ui.div("profile-mini",Ui.text(account.name().substring(0,1).toUpperCase(),"avatar"),
            Ui.div("profile-copy",Ui.text(account.name(),"profile-name"),Ui.text("Cabpool member","muted small"))),Ui.quiet("Sign out",authentication::logout));
        RouterLink home = new RouterLink("", BrowseView.class);
        home.add(Ui.brand());
        home.setClassName("nav-brand");
        home.getElement().setAttribute("aria-label", "Cabpool home");
        addToDrawer(Ui.div("sidebar", home,Ui.text("YOUR DAILY CONNECTION","nav-caption"),nav,footer));
        DrawerToggle toggle=new DrawerToggle();toggle.setAriaLabel("Toggle navigation");
        addToNavbar(Ui.div("topbar",Ui.div("topbar-start",toggle,new Span("Shared journeys")),Ui.text("One route. A fair split.","topbar-note")));
    }
}
