package ru.practicum.shareit.item;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.booking.Booking;
import ru.practicum.shareit.booking.BookingRepository;
import ru.practicum.shareit.booking.BookingStatus;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.request.ItemRequest;
import ru.practicum.shareit.request.ItemRequestRepository;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserRepository;

@Service
public class ItemServiceImpl implements ItemService {
    private final ItemRepository itemRepository;
    private final UserRepository userRepository;
    private final ItemRequestRepository requestRepository;
    private final BookingRepository bookingRepository;
    private final CommentRepository commentRepository;

    public ItemServiceImpl(ItemRepository items, UserRepository users, ItemRequestRepository requests) {
        this(items, users, requests, null, null);
    }

    @Autowired
    public ItemServiceImpl(ItemRepository items, UserRepository users, ItemRequestRepository requests,
                           BookingRepository bookings, CommentRepository comments) {
        this.itemRepository = items;
        this.userRepository = users;
        this.requestRepository = requests;
        this.bookingRepository = bookings;
        this.commentRepository = comments;
    }

    @Override
    @Transactional
    public ItemDto create(long userId, ItemDto dto) {
        User owner = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        ItemRequest request = null;
        if (dto.getRequestId() != null) {
            request = requestRepository.findById(dto.getRequestId())
                    .orElseThrow(() -> new NotFoundException("Запрос не найден"));
        }
        Item item = new Item(null, dto.getName(), dto.getDescription(), dto.getAvailable(), owner, request);
        return ItemMapper.toItemDto(itemRepository.save(item));
    }

    @Override
    @Transactional
    public ItemDto update(long userId, long itemId, ItemDto dto) {
        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new NotFoundException("Вещь не найдена"));
        if (!item.getOwner().getId().equals(userId)) {
            throw new NotFoundException("Вещь не найдена");
        }
        if (dto.getName() != null) {
            if (dto.getName().isBlank()) {
                throw new IllegalArgumentException("Название не может быть пустым");
            }
            item.setName(dto.getName());
        }
        if (dto.getDescription() != null) {
            if (dto.getDescription().isBlank()) {
                throw new IllegalArgumentException("Описание не может быть пустым");
            }
            item.setDescription(dto.getDescription());
        }
        if (dto.getAvailable() != null) {
            item.setAvailable(dto.getAvailable());
        }
        return ItemMapper.toItemDto(itemRepository.save(item));
    }

    @Override
    @Transactional(readOnly = true)
    public ItemDto get(long itemId) {
        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new NotFoundException("Вещь не найдена"));
        ItemDto dto = ItemMapper.toItemDto(item);
        dto.setComments(getComments(itemId));
        return dto;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ItemDto> getAll(long userId) {
        if (userRepository.findById(userId).isEmpty()) {
            throw new NotFoundException("Пользователь не найден");
        }
        List<Item> items = itemRepository.findAllByOwnerId(userId);
        if (items.isEmpty()) {
            return List.of();
        }

        List<Long> itemIds = items.stream().map(Item::getId).toList();
        Map<Long, List<CommentDto>> commentsByItem = commentRepository == null
                ? Map.of()
                : commentRepository.findAllByItem_IdInOrderByCreatedDesc(itemIds).stream()
                        .collect(Collectors.groupingBy(comment -> comment.getItem().getId(),
                                Collectors.mapping(this::toCommentDto, Collectors.toList())));

        LocalDateTime now = LocalDateTime.now();
        Map<Long, List<Booking>> bookingsByItem = bookingRepository == null
                ? Map.of()
                : bookingRepository.findRelevantForItems(itemIds, BookingStatus.APPROVED, now)
                        .stream().collect(Collectors.groupingBy(booking -> booking.getItem().getId()));

        return items.stream().map(item -> {
            ItemDto dto = ItemMapper.toItemDto(item);
            dto.setComments(commentsByItem.getOrDefault(item.getId(), List.of()));

            List<Booking> bookings = bookingsByItem.getOrDefault(item.getId(), List.of());
            Booking last = bookings.stream()
                    .filter(booking -> booking.getEnd().isBefore(now))
                    .max(Comparator.comparing(Booking::getEnd)).orElse(null);
            Booking next = bookings.stream()
                    .filter(booking -> booking.getStart().isAfter(now))
                    .min(Comparator.comparing(Booking::getStart)).orElse(null);

            dto.setLastBooking(last == null ? null
                    : new ru.practicum.shareit.booking.dto.BookingShortDto(last.getId(), last.getBooker().getId()));
            dto.setNextBooking(next == null ? null
                    : new ru.practicum.shareit.booking.dto.BookingShortDto(next.getId(), next.getBooker().getId()));
            return dto;
        }).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ItemDto> search(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        return itemRepository.search(text.trim()).stream().map(ItemMapper::toItemDto).toList();
    }

    @Override
    @Transactional
    public CommentDto addComment(long userId, long itemId, String text) {
        User author = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new NotFoundException("Вещь не найдена"));
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Текст комментария обязателен");
        }
        boolean rented = bookingRepository.existsByBooker_IdAndItem_IdAndStatusAndEndBefore(
                userId, itemId, BookingStatus.APPROVED, LocalDateTime.now());
        if (!rented) {
            throw new IllegalArgumentException("Оставить отзыв можно только после завершённой аренды");
        }
        Comment comment = commentRepository.save(new Comment(null, text, item, author, LocalDateTime.now()));
        return toCommentDto(comment);
    }

    private List<CommentDto> getComments(long itemId) {
        if (commentRepository == null) {
            return List.of();
        }
        return commentRepository.findAllByItem_IdOrderByCreatedDesc(itemId).stream()
                .map(this::toCommentDto).toList();
    }

    private CommentDto toCommentDto(Comment comment) {
        return new CommentDto(comment.getId(), comment.getText(),
                comment.getAuthor().getName(), comment.getCreated());
    }
}
