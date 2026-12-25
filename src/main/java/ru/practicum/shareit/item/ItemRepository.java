package ru.practicum.shareit.item;

import java.util.Collection;
import java.util.Optional;
import ru.practicum.shareit.item.model.Item;

public interface ItemRepository {
    Item save(Item item);

    Optional<Item> findById(long id);

    Collection<Item> findAllByOwnerId(long ownerId);

    Collection<Item> findAllByRequestId(long requestId);

    Collection<Item> search(String text);
}
