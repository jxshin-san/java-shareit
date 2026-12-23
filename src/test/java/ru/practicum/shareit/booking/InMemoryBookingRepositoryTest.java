package ru.practicum.shareit.booking;

import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryBookingRepositoryTest {
    private InMemoryBookingRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemoryBookingRepository();
    }

    @Test
    void saveShouldAssignIdAndFindBooking() {
        Booking booking = new Booking(null, LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(2), null, null, BookingStatus.WAITING);

        repository.save(booking);

        assertEquals(1L, booking.getId());
        assertTrue(repository.find(booking.getId()).isPresent());
    }

    @Test
    void allShouldReturnSavedBookings() {
        repository.save(new Booking(null, LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(2), null, null, BookingStatus.WAITING));

        assertEquals(1, repository.all().size());
    }
}
