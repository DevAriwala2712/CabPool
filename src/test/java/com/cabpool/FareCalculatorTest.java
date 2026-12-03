package com.cabpool;
import com.cabpool.ride.FareCalculator;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.assertj.core.api.Assertions.*;

class FareCalculatorTest {
    @Test void allocatesEveryPaisaInJoiningOrder() {
        assertThat(FareCalculator.split(10000, List.of(9L, 2L, 7L)).values()).containsExactly(3334L,3333L,3333L);
    }
    @Test void handlesEvenAndEmptyTrips() {
        assertThat(FareCalculator.split(60000, List.of(1L,2L,3L)).values()).containsExactly(20000L,20000L,20000L);
        assertThat(FareCalculator.split(60000, List.of())).isEmpty();
    }
    @Test void rejectsInvalidInputAndProtectsResult() {
        assertThatThrownBy(() -> FareCalculator.split(0,List.of(1L))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> FareCalculator.split(100,List.of(1L,1L))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> FareCalculator.split(100,List.of(1L)).put(2L,30L)).isInstanceOf(UnsupportedOperationException.class);
    }
}
