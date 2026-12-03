package com.cabpool.ui;

import com.cabpool.account.AccountService;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.textfield.*;
import com.vaadin.flow.router.*;
import com.vaadin.flow.data.value.ValueChangeMode;
import com.vaadin.flow.server.auth.AnonymousAllowed;

@Route("register") @PageTitle("Create account · Cabpool") @AnonymousAllowed
public class RegisterView extends Div {
    public RegisterView(AccountService accounts) {
        setClassName("auth-page");
        TextField name=new TextField("Full name");name.setMaxLength(80);name.setAutocomplete(Autocomplete.NAME);
        EmailField email=new EmailField("Email address");email.setMaxLength(254);
        PasswordField password=new PasswordField("Password");password.setHelperText("At least 10 characters. Use a unique password.");
        PasswordField confirm=new PasswordField("Confirm password");
        name.setValueChangeMode(ValueChangeMode.EAGER);
        email.setValueChangeMode(ValueChangeMode.EAGER);
        password.setValueChangeMode(ValueChangeMode.EAGER);
        confirm.setValueChangeMode(ValueChangeMode.EAGER);
        name.setRequiredIndicatorVisible(true);
        email.setRequiredIndicatorVisible(true);
        password.setRequiredIndicatorVisible(true);
        confirm.setRequiredIndicatorVisible(true);
        Div feedback = Ui.formFeedback();
        Div fields=Ui.div("form-stack",name,email,password,confirm);
        var submit=Ui.primary("Create account",()->{
            feedback.setText("");
            confirm.setInvalid(false);
            try {
                if (!password.getValue().equals(confirm.getValue())) {
                    confirm.setErrorMessage("Your passwords do not match.");
                    confirm.setInvalid(true);
                    confirm.focus();
                    return;
                }
                accounts.register(name.getValue(),email.getValue(),password.getValue());
                Ui.success("Your account is ready. Sign in to find a ride.");getUI().ifPresent(ui->ui.navigate(LoginView.class));
            } catch(IllegalArgumentException e) {feedback.setText(e.getMessage());}
        }); submit.setWidthFull();
        add(Ui.authStory(),Ui.div("auth-form-side",Ui.div("auth-form-wrap",Ui.text("MAKE ROOM FOR A BETTER COMMUTE","eyebrow"),
            new H1("Join the journey"),new Paragraph("Create your account to offer a ride or find a seat."),fields,feedback,submit,
            Ui.div("auth-switch",new Span("Already a member? "),new RouterLink("Sign in",LoginView.class)))));
    }
}
