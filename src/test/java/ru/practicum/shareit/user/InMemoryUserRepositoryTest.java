package ru.practicum.shareit.user;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryUserRepositoryTest {
    private InMemoryUserRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemoryUserRepository();
    }

    @Test
    void saveShouldAssignIdAndFindUser() {
        User saved = repository.save(new User(null, "Alex", "alex@example.com"));

        assertEquals(1L, saved.getId());
        assertTrue(repository.findById(saved.getId()).isPresent());
    }

    @Test
    void findAllShouldReturnUsersInIdOrder() {
        repository.save(new User(5L, "Second", "second@example.com"));
        repository.save(new User(2L, "First", "first@example.com"));

        assertEquals(2L, repository.findAll().iterator().next().getId());
    }

    @Test
    void deleteShouldRemoveUser() {
        User user = repository.save(new User(null, "Alex", "alex@example.com"));

        repository.deleteById(user.getId());

        assertFalse(repository.findById(user.getId()).isPresent());
    }

    @Test
    void emailChecksShouldIgnoreCaseAndExcludeCurrentUser() {
        repository.save(new User(1L, "Alex", "Alex@example.com"));

        assertTrue(repository.existsByEmail("ALEX@example.com"));
        assertFalse(repository.existsByEmailAndIdNot("alex@example.com", 1L));
        assertTrue(repository.existsByEmailAndIdNot("alex@example.com", 2L));
    }
}
