package com.cabpool;

import com.cabpool.account.AccountService;
import com.cabpool.ride.*;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import java.time.*;
import java.util.List;

/** Optional sample records for evaluation. Never enabled by default in the PostgreSQL profile. */
@Component
@ConditionalOnProperty(name="app.seed-demo",havingValue="true")
public class DemoData implements ApplicationRunner {
    private final AccountService accounts; private final RideService rides; private final JdbcTemplate jdbc;
    public DemoData(AccountService accounts,RideService rides,JdbcTemplate jdbc) {this.accounts=accounts;this.rides=rides;this.jdbc=jdbc;}
    @Override public void run(ApplicationArguments args) {
        if(jdbc.queryForObject("select count(*) from users",Long.class)>0) return;
        String[] names={"Asha Rao","Rohan Mehta","Meera Shah","Kabir Sen"};
        String[] emails={"asha@cabpool.test","rohan@cabpool.test","meera@cabpool.test","kabir@cabpool.test"};
        for(int i=0;i<names.length;i++) accounts.register(names[i],emails[i],"CabpoolDemo123!");
        var previous=SecurityContextHolder.getContext();
        try {
            LocalDate tomorrow=LocalDate.now().plusDays(1);
            as(emails[0]);long first=rides.create(new CreateRide("Campus Main Gate","Central Railway Station",tomorrow.atTime(8,30),"Swift Dzire","KA 01 AB 4821",4,60000));
            as(emails[1]);rides.join(first);
            rides.create(new CreateRide("Campus Main Gate","Airport · Terminal 1",tomorrow.atTime(10,0),"Toyota Innova","KA 03 MN 2910",6,150000));
            as(emails[2]);rides.create(new CreateRide("Library Square","City Centre Mall",tomorrow.atTime(12,15),"Hyundai Aura","KA 05 CD 7613",4,36000));
            as(emails[3]);rides.create(new CreateRide("Central Railway Station","Campus Main Gate",tomorrow.atTime(17,45),"Maruti Ertiga","KA 02 EF 5188",6,72000));
        } finally {SecurityContextHolder.setContext(previous);}
    }
    private void as(String email) {
        var context=SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new UsernamePasswordAuthenticationToken(email,"",List.of(new SimpleGrantedAuthority("ROLE_USER"))));
        SecurityContextHolder.setContext(context);
    }
}
