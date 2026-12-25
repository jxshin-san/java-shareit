package ru.practicum.shareit.request;

import java.util.List;
import java.util.Optional;

public interface ItemRequestRepository {
    ItemRequest save(ItemRequest request);

    Optional<ItemRequest> findById(long id);

    List<ItemRequest> all();
}
