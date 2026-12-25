package ru.practicum.shareit.item;

import java.util.Collection;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;
import ru.practicum.shareit.item.model.Item;

@Repository
public class InMemoryItemRepository implements ItemRepository {
    private final ConcurrentHashMap<Long, Item> items = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);

    @Override
    public Item save(Item item) {
        if (item.getId() == null) {
            item.setId(nextId.getAndIncrement());
        }
        items.put(item.getId(), item);
        return item;
    }

    @Override
    public Optional<Item> findById(long id) {
        return Optional.ofNullable(items.get(id));
    }

    @Override
    public Collection<Item> findAllByOwnerId(long ownerId) {
        return items.values().stream()
                .filter(item -> item.getOwner().getId().equals(ownerId))
                .sorted((first, second) -> first.getId().compareTo(second.getId()))
                .toList();
    }

    @Override
    public Collection<Item> findAllByRequestId(long requestId) {
        return items.values().stream()
                .filter(item -> item.getRequest() != null)
                .filter(item -> item.getRequest().getId().equals(requestId))
                .sorted((first, second) -> first.getId().compareTo(second.getId()))
                .toList();
    }

    @Override
    public Collection<Item> search(String text) {
        String query = text.toLowerCase();
        return items.values().stream()
                .filter(item -> Boolean.TRUE.equals(item.getAvailable()))
                .filter(item -> item.getName().toLowerCase().contains(query)
                        || item.getDescription() != null && item.getDescription().toLowerCase().contains(query))
                .sorted((first, second) -> first.getId().compareTo(second.getId()))
                .toList();
    }
}
