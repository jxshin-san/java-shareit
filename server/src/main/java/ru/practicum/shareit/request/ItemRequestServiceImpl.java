package ru.practicum.shareit.request;

import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.request.dto.ItemRequestItemDto;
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
    @Transactional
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
    @Transactional(readOnly = true)
    public List<ItemRequestDto> getOwn(long userId) {
        ensureUserExists(userId);
        return repository.findAllByRequestor_IdOrderByCreatedDesc(userId).stream()
                .map(this::toDto)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ItemRequestDto getById(long requestId) {
        ItemRequest request = repository.findById(requestId)
                .orElseThrow(() -> new NotFoundException("Запрос не найден"));
        return toDto(request);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ItemRequestDto> getAll(long userId, int from, int size) {
        ensureUserExists(userId);
        if (from < 0 || size <= 0) {
            throw new IllegalArgumentException("Параметры пагинации должны быть положительными");
        }

        int limit = Math.addExact(from, size);
        List<ItemRequest> requests = repository
                .findAllByRequestor_IdNotOrderByCreatedDesc(userId, PageRequest.of(0, limit));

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
        List<ItemRequestItemDto> items = itemRepository
                .findAllByRequestId(request.getId()).stream()
                .map(item -> new ItemRequestItemDto(item.getId(), item.getName(), item.getOwner().getId()))
                .toList();
        return new ItemRequestDto(request.getId(), request.getDescription(), request.getCreated(), items);
    }
}
