package ru.practicum.shareit.request;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.practicum.shareit.user.User;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryItemRequestRepositoryTest {
    private InMemoryItemRequestRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemoryItemRequestRepository();
    }

    @Test
    void saveShouldAssignIdAndFindRequest() {
        ItemRequest request = new ItemRequest(null, "Need a drill",
                new User(1L, "Alex", "alex@example.com"), null);

        repository.save(request);

        assertEquals(1L, request.getId());
        assertTrue(repository.findById(1L).isPresent());
    }

    @Test
    void allShouldReturnSavedRequests() {
        repository.save(new ItemRequest(null, "Need a drill",
                new User(1L, "Alex", "alex@example.com"), null));

        assertEquals(1, repository.all().size());
    }
}
