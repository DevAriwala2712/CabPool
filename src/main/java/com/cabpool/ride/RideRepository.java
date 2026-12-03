package com.cabpool.ride;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;
import java.sql.PreparedStatement;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public class RideRepository {
    private final JdbcTemplate jdbc;
    public RideRepository(JdbcTemplate jdbc) { this.jdbc=jdbc; }
    private static final String SELECT="""
        select r.*, u.name organizer, c.label cab_label, c.registration, c.capacity,
        (select count(*) from bookings b where b.ride_id=r.id and b.status='ACTIVE') occupied,
        coalesce((select b.status from bookings b where b.ride_id=r.id and b.user_id=?),'NONE') my_status
        from rides r join users u on u.id=r.organizer_id join cabs c on c.id=r.cab_id
        """;
    private static final RowMapper<RideSummary> MAPPER=(rs,row)->new RideSummary(rs.getLong("id"),rs.getLong("organizer_id"),
        rs.getString("organizer"),rs.getString("pickup"),rs.getString("destination"),rs.getTimestamp("departure").toLocalDateTime(),
        rs.getString("cab_label"),rs.getString("registration"),rs.getInt("capacity"),rs.getLong("total_fare_paise"),
        RideStatus.valueOf(rs.getString("status")),rs.getInt("occupied"),rs.getString("my_status").equals("ACTIVE"),rs.getString("my_status"));
    public List<RideSummary> upcoming(long userId, LocalDateTime now) {
        return jdbc.query(SELECT+" where r.departure>? and r.status='OPEN' order by r.departure,r.id",MAPPER,userId,now);
    }
    public List<RideSummary> mine(long userId) {
        return jdbc.query(SELECT+" where r.organizer_id=? or exists(select 1 from bookings b where b.ride_id=r.id and b.user_id=?) order by r.departure desc,r.id desc",MAPPER,userId,userId,userId);
    }
    public RideSummary get(long id,long userId) {
        return jdbc.query(SELECT+" where r.id=?",MAPPER,userId,id).stream().findFirst()
            .orElseThrow(()->new IllegalArgumentException("This ride could not be found."));
    }
    public void lock(long id) {
        if(jdbc.queryForList("select id from rides where id=? for update",Long.class,id).isEmpty())
            throw new IllegalArgumentException("This ride could not be found.");
    }
    public List<Passenger> passengers(long id) {
        return jdbc.query("""
            select u.id,u.name,b.final_share_paise from bookings b join users u on u.id=b.user_id
            where b.ride_id=? and b.status='ACTIVE' order by b.joined_at,b.id
            """,(rs,row)->new Passenger(rs.getLong("id"),rs.getString("name"),rs.getLong("final_share_paise")),id);
    }
    public long insertCab(String label, String registration, int capacity) {
        return insertReturningId(
                "insert into cabs(label, registration, capacity) values (?, ?, ?)",
                label, registration, capacity);
    }

    public long insertRide(long organizerId, long cabId, String pickup, String destination,
                           LocalDateTime departure, long totalFarePaise) {
        return insertReturningId("""
                insert into rides(organizer_id, cab_id, pickup, destination, departure, total_fare_paise)
                values (?, ?, ?, ?, ?, ?)
                """, organizerId, cabId, pickup, destination, departure, totalFarePaise);
    }

    private long insertReturningId(String sql, Object... args) {
        var keys=new GeneratedKeyHolder();
        jdbc.update(connection->{
            PreparedStatement statement=connection.prepareStatement(sql,new String[]{"id"});
            for (int i = 0; i < args.length; i++) {
                statement.setObject(i + 1, args[i]);
            }
            return statement;
        },keys);
        return keys.getKey().longValue();
    }
    public void book(long rideId,long userId,LocalDateTime joined) {
        int changed=jdbc.update("update bookings set status='ACTIVE',joined_at=?,final_share_paise=null where ride_id=? and user_id=?",joined,rideId,userId);
        if(changed==0) jdbc.update("insert into bookings(ride_id,user_id,joined_at) values(?,?,?)",rideId,userId,joined);
    }
    public void cancelSeat(long rideId,long userId) { jdbc.update("update bookings set status='CANCELLED',final_share_paise=null where ride_id=? and user_id=?",rideId,userId); }
    public void changeStatus(long id, RideStatus status) {
        jdbc.update("update rides set status=? where id=?", status.name(), id);
    }
    public void saveShare(long rideId,long userId,long share) { jdbc.update("update bookings set final_share_paise=? where ride_id=? and user_id=?",share,rideId,userId); }
    public void cancelAll(long id) { jdbc.update("update bookings set status='CANCELLED',final_share_paise=null where ride_id=?",id); }
}
