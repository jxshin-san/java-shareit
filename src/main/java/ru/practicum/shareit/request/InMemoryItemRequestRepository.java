package ru.practicum.shareit.request;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Repository;

@Repository
public class InMemoryItemRequestRepository implements ItemRequestRepository {
    private final Map<Long, ItemRequest> data = new ConcurrentHashMap<>();
    private final AtomicLong ids = new AtomicLong(1);

    @Override
    public ItemRequest save(ItemRequest request) {
        if (request.getId() == null) {
            request.setId(ids.getAndIncrement());
        }
        data.put(request.getId(), request);
        return request;
    }

    @Override
    public Optional<ItemRequest> findById(long id) {
        return Optional.ofNullable(data.get(id));
    }

    @Override
    public List<ItemRequest> all() {
        return new ArrayList<>(data.values());
    }
}
