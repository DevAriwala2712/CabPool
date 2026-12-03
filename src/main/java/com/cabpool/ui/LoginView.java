package com.cabpool.ui;

import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.login.*;
import com.vaadin.flow.router.*;
import com.vaadin.flow.server.auth.AnonymousAllowed;

@Route("login") @PageTitle("Sign in · Cabpool") @AnonymousAllowed
public class LoginView extends Div implements BeforeEnterObserver {
    private final LoginForm form=new LoginForm();
    public LoginView() {
        setClassName("auth-page");
        LoginI18n i18n=LoginI18n.createDefault();
        i18n.getForm().setTitle("Welcome back");i18n.getForm().setUsername("Email address");i18n.getForm().setSubmit("Sign in");
        i18n.getErrorMessage().setTitle("We couldn't sign you in"); i18n.getErrorMessage().setMessage("Check your email and password, then try again.");
        form.setI18n(i18n);form.setAction("login");form.setForgotPasswordButtonVisible(false);
        add(Ui.authStory(),Ui.div("auth-form-side",Ui.div("auth-form-wrap",Ui.text("YOUR JOURNEY STARTS HERE","eyebrow"),form,
            Ui.div("auth-switch",new Span("New to Cabpool? "),new RouterLink("Create an account",RegisterView.class)))));
    }
    @Override public void beforeEnter(BeforeEnterEvent event) { form.setError(event.getLocation().getQueryParameters().getParameters().containsKey("error")); }
}
