package ru.practicum.shareit.booking;

import ru.practicum.shareit.booking.dto.BookingDto;

import java.util.List;

public interface BookingService {
    BookingDto create(long userId, BookingDto dto);

    BookingDto approve(long ownerId, long bookingId, boolean approved);

    BookingDto get(long userId, long bookingId);

    List<BookingDto> byBooker(long userId, String state);

    List<BookingDto> byOwner(long userId, String state);
}
