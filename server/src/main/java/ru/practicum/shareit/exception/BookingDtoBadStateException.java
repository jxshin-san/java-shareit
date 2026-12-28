package ru.practicum.shareit.exception;

public class BookingDtoBadStateException extends BadRequestException {
    public BookingDtoBadStateException(String message) {
        super(message);
    }
}
