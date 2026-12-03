package com.cabpool;

import com.cabpool.account.*;
import com.cabpool.ride.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:pooltest;MODE=PostgreSQL;DB_CLOSE_DELAY=-1", "spring.datasource.username=sa", "spring.datasource.password=", "spring.datasource.driver-class-name=org.h2.Driver", "app.seed-demo=false", "vaadin.productionMode=true"})
class PoolingIntegrationTest {
    @Autowired AccountService accounts;
    @Autowired RideService rides;
    @Autowired JdbcTemplate jdbc;
    private String owner, guest, other;
    @BeforeEach void setup() {
        String tag=UUID.randomUUID().toString().substring(0,8);
        owner="owner"+tag+"@test.com"; guest="guest"+tag+"@test.com"; other="other"+tag+"@test.com";
        accounts.register("Owner",owner,"Securepass123!"); accounts.register("Guest",guest,"Securepass123!"); accounts.register("Other",other,"Securepass123!");
        login(owner);
    }
    @AfterEach void clear() { SecurityContextHolder.clearContext(); }
    static void login(String email) {
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(email,"unused", List.of(new SimpleGrantedAuthority("ROLE_USER"))));
    }
    private long trip(int capacity,long fare) {
        return rides.create(new CreateRide("Campus Gate","Railway Station",LocalDateTime.now().plusDays(1),"Sedan","KA01AB1234",capacity,fare));
    }
    @Test void hashesPasswordsAndNormalizesEmails() {
        String hash=jdbc.queryForObject("select password_hash from users where email=?",String.class,owner);
        assertThat(hash).startsWith("$2").isNotEqualTo("Securepass123!");
        assertThatThrownBy(()->accounts.register("Duplicate"," "+owner.toUpperCase()+" ","Securepass123!")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(()->accounts.register("X","bad-email","short")).isInstanceOf(IllegalArgumentException.class);
    }
    @Test void joinsCancelsRejoinsAndFinalizesExactly() {
        long id=trip(3,10000); login(guest); rides.join(id); login(other); rides.join(id);
        assertThat(rides.detail(id).passengers()).extracting(Passenger::sharePaise).containsExactly(3334L,3333L,3333L);
        rides.cancelSeat(id); assertThat(rides.detail(id).passengers()).hasSize(2);
        rides.join(id); login(owner); rides.finalizeRide(id);
        assertThat(rides.detail(id).ride().status()).isEqualTo(RideStatus.FINALIZED);
        assertThat(jdbc.queryForObject("select sum(final_share_paise) from bookings where ride_id=? and status='ACTIVE'",Long.class,id)).isEqualTo(10000L);
        login(guest); assertThatThrownBy(()->rides.cancelSeat(id)).isInstanceOf(IllegalStateException.class);
    }
    @Test void refusesDuplicatesFullRidesAndWrongOwner() {
        long id=trip(2,60000); assertThatThrownBy(()->rides.join(id)).isInstanceOf(IllegalStateException.class);
        login(guest); rides.join(id); assertThatThrownBy(()->rides.finalizeRide(id)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(()->rides.cancelTrip(id)).isInstanceOf(IllegalStateException.class);
        login(other); assertThatThrownBy(()->rides.join(id)).isInstanceOf(IllegalStateException.class);
        assertThat(rides.detail(id).passengers()).hasSize(2);
    }
    @Test void requiresAuthenticationAndClosesAtDeparture() {
        long id=trip(4,60000); jdbc.update("update rides set departure=? where id=?",LocalDateTime.now().minusMinutes(1),id);
        login(guest); assertThatThrownBy(()->rides.join(id)).isInstanceOf(IllegalStateException.class);
        login(owner); assertThatThrownBy(()->rides.cancelSeat(id)).isInstanceOf(IllegalStateException.class);
        long rideCount = jdbc.queryForObject("select count(*) from rides", Long.class);
        SecurityContextHolder.clearContext();
        assertThatThrownBy(() -> trip(4, 60000)).isInstanceOf(AccessDeniedException.class);
        assertThat(jdbc.queryForObject("select count(*) from rides", Long.class)).isEqualTo(rideCount);
    }
    @Test void emptyRidesCanBeRejoinedAndHistoryIsRetained() {
        long id=trip(4,60000); rides.cancelSeat(id);
        assertThat(rides.detail(id).passengers()).isEmpty(); assertThatThrownBy(()->rides.finalizeRide(id)).isInstanceOf(IllegalStateException.class);
        assertThat(rides.mine()).extracting(RideSummary::id).contains(id);
        login(guest); rides.join(id); rides.cancelSeat(id);
        assertThat(rides.mine()).extracting(RideSummary::id).contains(id);
    }
    @Test void preventsOverbookingUnderConcurrentRequests() throws Exception {
        long id=trip(2,60000); var start=new CountDownLatch(1); var executor=Executors.newFixedThreadPool(2);
        try {
            List<Future<Boolean>> futures=new ArrayList<>();
            for(String email:List.of(guest,other)) futures.add(executor.submit(()->{
                login(email); start.await();
                try { rides.join(id); return true; } catch(IllegalStateException e) { return false; }
                finally { SecurityContextHolder.clearContext(); }
            }));
            start.countDown(); int successes=0; for(var f:futures) if(f.get(10,TimeUnit.SECONDS)) successes++;
            assertThat(successes).isEqualTo(1); assertThat(rides.detail(id).passengers()).hasSize(2);
        } finally {executor.shutdownNow();}
    }
    @Test void organizerCanSettleFaresAfterDepartureWithoutReopeningSeats() {
        long id = trip(3, 60000);
        login(guest);
        rides.join(id);
        jdbc.update("update rides set departure=? where id=?", LocalDateTime.now().minusMinutes(1), id);
        assertThatThrownBy(() -> rides.cancelSeat(id)).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> rides.finalizeRide(id)).isInstanceOf(IllegalStateException.class);

        login(owner);
        rides.finalizeRide(id);
        assertThat(rides.detail(id).passengers()).extracting(Passenger::sharePaise).containsExactly(30000L, 30000L);
        rides.complete(id);
        assertThat(rides.detail(id).ride().status()).isEqualTo(RideStatus.COMPLETED);
    }
    @Test void futureRideCannotBeCompletedAndPassengerNamesArePrivate() {
        long id = trip(3, 60000);
        login(guest);
        rides.join(id);
        login(other);
        assertThat(rides.detail(id).passengers()).extracting(Passenger::name)
            .containsExactly("Passenger 1", "Passenger 2");
        login(guest);
        assertThat(rides.detail(id).passengers()).extracting(Passenger::name).containsExactly("Owner", "Guest");
        login(owner);
        rides.finalizeRide(id);
        assertThatThrownBy(() -> rides.complete(id)).isInstanceOf(IllegalStateException.class);
        assertThat(rides.detail(id).ride().status()).isEqualTo(RideStatus.FINALIZED);
    }

    @Test void validatesRegistrationAfterConvertingToUppercase() {
        var departure = LocalDateTime.now().plusDays(1);
        var input = new CreateRide("North Gate", "Station", departure, "Sedan", "ß".repeat(16), 4, 60000);
        assertThatThrownBy(() -> rides.create(input)).isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("Registration");
    }

    @Test void validatesTripAndCancelsAllSeatsAtomically() {
        assertThatThrownBy(()->rides.create(new CreateRide("Same","same",LocalDateTime.now().plusDays(1),"Cab","KA123",4,100))).isInstanceOf(IllegalArgumentException.class);
        long id=trip(4,60000); login(guest); rides.join(id); login(owner); rides.cancelTrip(id);
        assertThat(rides.detail(id).ride().status()).isEqualTo(RideStatus.CANCELLED); assertThat(rides.detail(id).passengers()).isEmpty();
        assertThat(jdbc.queryForObject("select count(*) from bookings where ride_id=? and status='CANCELLED'",Long.class,id)).isEqualTo(2);
    }
}
