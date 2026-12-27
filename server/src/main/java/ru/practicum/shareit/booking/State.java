package ru.practicum.shareit.booking;

import java.util.Locale;
import ru.practicum.shareit.exception.BookingDtoBadStateException;

public enum State {
    ALL,
    PAST,
    CURRENT,
    FUTURE,
    WAITING,
    REJECTED;

    public static State validateStatus(String text) {
        try {
            return State.valueOf(text.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new BookingDtoBadStateException("Unknown state: " + text);
        }
    }
}
