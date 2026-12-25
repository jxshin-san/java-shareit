package ru.practicum.shareit.booking;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.practicum.shareit.exception.ConflictException;
import ru.practicum.shareit.exception.ForbiddenException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.ItemRepository;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserRepository;
import ru.practicum.shareit.booking.dto.BookingDto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookingServiceImplTest {
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private ItemRepository itemRepository;
    @Mock
    private UserRepository userRepository;

    private BookingServiceImpl service;
    private User owner;
    private User booker;
    private Item item;

    @BeforeEach
    void setUp() {
        service = new BookingServiceImpl(bookingRepository, itemRepository, userRepository);
        owner = new User(1L, "Owner", "owner@example.com");
        booker = new User(2L, "Booker", "booker@example.com");
        item = new Item(10L, "Drill", "Power drill", true, owner, null);
    }

    @Test
    void createShouldSaveWaitingBooking() {
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        LocalDateTime end = start.plusDays(1);
        when(userRepository.findById(2L)).thenReturn(Optional.of(booker));
        when(itemRepository.findById(10L)).thenReturn(Optional.of(item));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> {
            Booking booking = invocation.getArgument(0);
            booking.setId(100L);
            return booking;
        });

        BookingDto result = service.create(2L, new BookingDto(null, start, end, 10L, null, null));

        assertEquals(100L, result.getId());
        assertEquals("WAITING", result.getStatus());
        assertEquals(2L, result.getBookerId());
    }

    @Test
    void createShouldRejectBookingOwnItem() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(itemRepository.findById(10L)).thenReturn(Optional.of(item));

        assertThrows(ConflictException.class, () -> service.create(1L,
                new BookingDto(null, LocalDateTime.now().plusDays(1),
                        LocalDateTime.now().plusDays(2), 10L, null, null)));
    }

    @Test
    void createShouldRejectUnavailableItem() {
        item.setAvailable(false);
        when(userRepository.findById(2L)).thenReturn(Optional.of(booker));
        when(itemRepository.findById(10L)).thenReturn(Optional.of(item));

        assertThrows(IllegalArgumentException.class, () -> service.create(2L,
                new BookingDto(null, LocalDateTime.now().plusDays(1),
                        LocalDateTime.now().plusDays(2), 10L, null, null)));
    }

    @Test
    void createShouldRejectInvalidPeriod() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(booker));
        when(itemRepository.findById(10L)).thenReturn(Optional.of(item));
        LocalDateTime start = LocalDateTime.now().plusDays(2);

        assertThrows(IllegalArgumentException.class, () -> service.create(2L,
                new BookingDto(null, start, start.minusDays(1), 10L, null, null)));
    }

    @Test
    void approveShouldChangeWaitingStatus() {
        Booking booking = new Booking(100L, LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(2), item, booker, BookingStatus.WAITING);
        when(bookingRepository.find(100L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(booking)).thenReturn(booking);

        BookingDto result = service.approve(1L, 100L, true);

        assertEquals("APPROVED", result.getStatus());
    }

    @Test
    void approveShouldRejectNonOwner() {
        Booking booking = new Booking(100L, LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(2), item, booker, BookingStatus.WAITING);
        when(bookingRepository.find(100L)).thenReturn(Optional.of(booking));

        assertThrows(ForbiddenException.class, () -> service.approve(2L, 100L, true));
    }

    @Test
    void getShouldAllowBookerAndOwnerOnly() {
        Booking booking = new Booking(100L, LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(2), item, booker, BookingStatus.WAITING);
        when(bookingRepository.find(100L)).thenReturn(Optional.of(booking));

        assertEquals(100L, service.get(2L, 100L).getId());
        assertEquals(100L, service.get(1L, 100L).getId());
        assertThrows(NotFoundException.class, () -> service.get(3L, 100L));
    }

    @Test
    void byBookerShouldFilterBookingsAndRejectUnknownState() {
        Booking booking = new Booking(100L, LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(2), item, booker, BookingStatus.WAITING);
        when(userRepository.findById(2L)).thenReturn(Optional.of(booker));
        when(bookingRepository.findForUserByState(eq(2L), eq(false), any(String.class), any(LocalDateTime.class)))
                .thenReturn(List.of(booking));

        assertEquals(1, service.byBooker(2L, "WAITING").size());
        assertEquals(1, service.byBooker(2L, "waiting").size());
        assertThrows(IllegalArgumentException.class, () -> service.byBooker(2L, "INVALID"));
    }

    @Test
    void byOwnerShouldReturnBookingsForItemsOwnedByUser() {
        Booking booking = new Booking(100L, LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(2), item, booker, BookingStatus.WAITING);
        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(bookingRepository.findForUserByState(eq(1L), eq(true), any(String.class), any(LocalDateTime.class)))
                .thenReturn(List.of(booking));

        assertEquals(1, service.byOwner(1L, "ALL").size());
    }

    @Test
    void getShouldFailWhenBookingDoesNotExist() {
        when(bookingRepository.find(404L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.get(2L, 404L));
    }

}
