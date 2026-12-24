package ru.practicum.shareit.exception;

public class BookingDtoBadStateException extends IllegalArgumentException {
    public BookingDtoBadStateException(String message) {
        super(message);
    }
}
