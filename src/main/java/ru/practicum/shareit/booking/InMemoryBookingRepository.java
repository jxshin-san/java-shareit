package ru.practicum.shareit.booking;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

@Repository
public class InMemoryBookingRepository implements BookingRepository {
    private final Map<Long, Booking> data = new ConcurrentHashMap<>();
    private final AtomicLong ids = new AtomicLong(1);

    @Override
    public Booking save(Booking booking) {
        if (booking.getId() == null) {
            booking.setId(ids.getAndIncrement());
        }
        data.put(booking.getId(), booking);
        return booking;
    }

    @Override
    public Optional<Booking> find(long id) {
        return Optional.ofNullable(data.get(id));
    }

    @Override
    public List<Booking> all() {
        return new ArrayList<>(data.values());
    }
}
