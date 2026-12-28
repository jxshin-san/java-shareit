package ru.practicum.shareit.booking;

import java.util.Locale;
import ru.practicum.shareit.exception.BadRequestException;

public enum State {
    ALL,
    PAST,
    CURRENT,
    FUTURE,
    WAITING,
    REJECTED;

    public static State from(String text) {
        if (text == null || text.isBlank()) {
            return ALL;
        }
        try {
            return State.valueOf(text.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new BadRequestException("Unknown state: " + text);
        }
    }
}
