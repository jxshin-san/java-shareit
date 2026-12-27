package ru.practicum.shareit.request;

import java.util.List;
import ru.practicum.shareit.request.dto.ItemRequestDto;

public interface ItemRequestService {
    ItemRequestDto create(long userId, String description);

    List<ItemRequestDto> getOwn(long userId);

    ItemRequestDto getById(long requestId);

    List<ItemRequestDto> getAll(long userId, int from, int size);
}
