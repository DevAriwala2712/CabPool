package com.cabpool.ride;
import java.util.*;

public final class FareCalculator {
    private FareCalculator() { }
    public static Map<Long,Long> split(long total, List<Long> passengerIds) {
        if(total<=0 || passengerIds==null || passengerIds.stream().anyMatch(Objects::isNull)
                || new HashSet<>(passengerIds).size()!=passengerIds.size())
            throw new IllegalArgumentException("A positive fare and unique passengers are required.");
        Map<Long,Long> shares=new LinkedHashMap<>();
        if(!passengerIds.isEmpty()) {
            long base=total/passengerIds.size(), remainder=total%passengerIds.size();
            // Joining order determines who pays each leftover paisa; no money is lost.
            for(int i=0;i<passengerIds.size();i++) shares.put(passengerIds.get(i),base+(i<remainder?1:0));
        }
        return Collections.unmodifiableMap(shares);
    }
}
