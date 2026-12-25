package ru.practicum.shareit.user;

import java.util.Collection;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public class InMemoryUserRepository {
    private final ConcurrentHashMap<Long, User> users = new ConcurrentHashMap<>();
    private final AtomicLong nextId = new AtomicLong(1);

    public User save(User user) {
        if (user.getId() == null) {
            user.setId(nextId.getAndIncrement());
        }
        users.put(user.getId(), user);
        return user;
    }

    public Optional<User> findById(long id) {
        return Optional.ofNullable(users.get(id));
    }

    public Collection<User> findAll() {
        return users.values().stream()
                .sorted((first, second) -> first.getId().compareTo(second.getId()))
                .toList();
    }

    public void deleteById(long id) {
        users.remove(id);
    }

    public boolean existsByEmail(String email) {
        return users.values().stream().anyMatch(user -> user.getEmail().equalsIgnoreCase(email));
    }

    public boolean existsByEmailAndIdNot(String email, long id) {
        return users.values().stream()
                .anyMatch(user -> !user.getId().equals(id) && user.getEmail().equalsIgnoreCase(email));
    }
}
