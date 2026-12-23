package ru.practicum.shareit.booking;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.exception.ConflictException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.ItemRepository;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserRepository;

@Service
public class BookingServiceImpl implements BookingService {
    private final BookingRepository repository;
    private final ItemRepository itemRepository;
    private final UserRepository userRepository;

    public BookingServiceImpl(BookingRepository repository,
                              ItemRepository itemRepository,
                              UserRepository userRepository) {
        this.repository = repository;
        this.itemRepository = itemRepository;
        this.userRepository = userRepository;
    }

    private User findUser(long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
    }

    private BookingDto toDto(Booking booking) {
        return new BookingDto(
                booking.getId(),
                booking.getStart(),
                booking.getEnd(),
                booking.getItem().getId(),
                booking.getBooker().getId(),
                booking.getStatus().name()
        );
    }

    @Override
    public BookingDto create(long userId, BookingDto dto) {
        User booker = findUser(userId);
        Item item = itemRepository.findById(dto.getItemId())
                .orElseThrow(() -> new NotFoundException("Вещь не найдена"));

        if (item.getOwner().getId().equals(userId)) {
            throw new ConflictException("Нельзя бронировать свою вещь");
        }
        if (!Boolean.TRUE.equals(item.getAvailable())) {
            throw new ConflictException("Вещь недоступна");
        }
        if (dto.getStart() == null || dto.getEnd() == null
                || !dto.getStart().isBefore(dto.getEnd())
                || !dto.getStart().isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("Некорректный период бронирования");
        }

        Booking booking = new Booking();
        booking.setStart(dto.getStart());
        booking.setEnd(dto.getEnd());
        booking.setItem(item);
        booking.setBooker(booker);
        booking.setStatus(BookingStatus.WAITING);
        return toDto(repository.save(booking));
    }

    @Override
    public BookingDto approve(long ownerId, long bookingId, boolean approved) {
        Booking booking = repository.find(bookingId)
                .orElseThrow(() -> new NotFoundException("Бронирование не найдено"));
        if (!booking.getItem().getOwner().getId().equals(ownerId)) {
            throw new NotFoundException("Бронирование не найдено");
        }
        if (booking.getStatus() != BookingStatus.WAITING) {
            throw new ConflictException("Статус уже изменён");
        }

        booking.setStatus(approved ? BookingStatus.APPROVED : BookingStatus.REJECTED);
        return toDto(repository.save(booking));
    }

    @Override
    public BookingDto get(long userId, long bookingId) {
        Booking booking = repository.find(bookingId)
                .orElseThrow(() -> new NotFoundException("Бронирование не найдено"));
        boolean isBooker = booking.getBooker().getId().equals(userId);
        boolean isOwner = booking.getItem().getOwner().getId().equals(userId);
        if (!isBooker && !isOwner) {
            throw new NotFoundException("Бронирование не найдено");
        }
        return toDto(booking);
    }

    @Override
    public List<BookingDto> byBooker(long userId, String state) {
        findUser(userId);
        return filter(repository.all().stream()
                .filter(booking -> booking.getBooker().getId().equals(userId)), state);
    }

    @Override
    public List<BookingDto> byOwner(long userId, String state) {
        findUser(userId);
        return filter(repository.all().stream()
                .filter(booking -> booking.getItem().getOwner().getId().equals(userId)), state);
    }

    private List<BookingDto> filter(Stream<Booking> bookings, String state) {
        Stream<Booking> filtered = bookings;
        LocalDateTime now = LocalDateTime.now();

        if (state == null || state.equals("ALL")) {
            // No filtering is required.
        } else if (state.equals("CURRENT")) {
            filtered = filtered.filter(booking -> !booking.getStart().isAfter(now)
                    && !booking.getEnd().isBefore(now));
        } else if (state.equals("PAST")) {
            filtered = filtered.filter(booking -> booking.getEnd().isBefore(now));
        } else if (state.equals("FUTURE")) {
            filtered = filtered.filter(booking -> booking.getStart().isAfter(now));
        } else if (state.equals("WAITING") || state.equals("REJECTED")) {
            filtered = filtered.filter(booking -> booking.getStatus().name().equals(state));
        } else {
            throw new IllegalArgumentException("Неизвестное состояние");
        }

        return filtered.sorted(Comparator.comparing(Booking::getStart).reversed())
                .map(this::toDto)
                .toList();
    }
}
