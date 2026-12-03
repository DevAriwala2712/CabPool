package com.cabpool.ui;
import com.cabpool.account.AccountService;
import com.vaadin.flow.component.html.*;
import com.vaadin.flow.component.textfield.*;
import com.vaadin.flow.router.*;
import com.vaadin.flow.data.value.ValueChangeMode;
import jakarta.annotation.security.PermitAll;

@Route(value="account",layout=MainLayout.class) @PageTitle("Account · Cabpool") @PermitAll
public class AccountView extends Div {
    public AccountView(AccountService service) {
        setClassName("page");var account=service.current();
        TextField name=new TextField("Full name");name.setValue(account.name());name.setMaxLength(80);
        name.setValueChangeMode(ValueChangeMode.EAGER);
        EmailField email=new EmailField("Email address");email.setValue(account.email());email.setReadOnly(true);
        Div feedback = Ui.formFeedback();
        add(Ui.header("YOUR PROFILE","A name for every journey.","Your name appears on rides you organize and to the people sharing your cab."),Ui.div("form-panel account-panel",Ui.div("form-stack",name,email),feedback,
            Ui.primary("Save changes",()->{try {service.updateName(name.getValue());Ui.success("Your name is updated.");getUI().ifPresent(ui->ui.getPage().reload());}catch(IllegalArgumentException e){feedback.setText(e.getMessage());}})));
    }
}
