package ru.practicum.shareit.user;

import java.util.Collection;
import java.util.Optional;

public interface UserRepository {
    User save(User user);

    Optional<User> findById(long id);

    Collection<User> findAll();

    void deleteById(long id);

    boolean existsByEmail(String email);

    boolean existsByEmailAndIdNot(String email, long id);
}
