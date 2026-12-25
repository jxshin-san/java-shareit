package ru.practicum.shareit.request;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.ItemMapper;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.ItemRepository;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserRepository;

@Service
public class ItemRequestServiceImpl implements ItemRequestService {
    private final ItemRequestRepository repository;
    private final UserRepository userRepository;
    private final ItemRepository itemRepository;

    public ItemRequestServiceImpl(ItemRequestRepository repository,
                                  UserRepository userRepository,
                                  ItemRepository itemRepository) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.itemRepository = itemRepository;
    }

    @Override
    public ItemRequestDto create(long userId, String description) {
        User requestor = userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Описание обязательно");
        }

        ItemRequest request = new ItemRequest();
        request.setDescription(description);
        request.setRequestor(requestor);
        request.setCreated(LocalDateTime.now());
        repository.save(request);
        return toDto(request);
    }

    @Override
    public List<ItemRequestDto> getOwn(long userId) {
        ensureUserExists(userId);
        return repository.all().stream()
                .filter(request -> request.getRequestor().getId().equals(userId))
                .sorted(Comparator.comparing(ItemRequest::getCreated).reversed())
                .map(this::toDto)
                .toList();
    }

    @Override
    public List<ItemRequestDto> getAll(long userId, int from, int size) {
        ensureUserExists(userId);
        if (from < 0 || size <= 0) {
            throw new IllegalArgumentException("Параметры пагинации должны быть положительными");
        }

        List<ItemRequest> requests = repository.all().stream()
                .filter(request -> !request.getRequestor().getId().equals(userId))
                .sorted(Comparator.comparing(ItemRequest::getCreated).reversed())
                .toList();

        if (from >= requests.size()) {
            return List.of();
        }
        return requests.stream()
                .skip(from)
                .limit(size)
                .map(this::toDto)
                .toList();
    }

    private void ensureUserExists(long userId) {
        userRepository.findById(userId)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
    }

    private ItemRequestDto toDto(ItemRequest request) {
        List<ItemDto> items = itemRepository
                .findAllByRequestId(request.getId()).stream()
                .map(ItemMapper::toItemDto)
                .toList();
        return new ItemRequestDto(request.getId(), request.getDescription(), request.getCreated(), items);
    }
}
