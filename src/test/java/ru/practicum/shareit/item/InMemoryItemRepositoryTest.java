package ru.practicum.shareit.item;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.request.ItemRequest;
import ru.practicum.shareit.user.User;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryItemRepositoryTest {
    private InMemoryItemRepository repository;
    private User owner;
    private ItemRequest request;

    @BeforeEach
    void setUp() {
        repository = new InMemoryItemRepository();
        owner = new User(1L, "Owner", "owner@example.com");
        request = new ItemRequest(7L, "Need a drill", owner, null);
    }

    @Test
    void saveShouldAssignIdAndFindItem() {
        Item saved = repository.save(new Item(null, "Drill", "Power drill", true, owner, null));

        assertEquals(1L, saved.getId());
        assertTrue(repository.findById(saved.getId()).isPresent());
    }

    @Test
    void findAllByOwnerShouldReturnOnlyOwnerItemsInIdOrder() {
        repository.save(new Item(9L, "Second", "Description", true, owner, null));
        repository.save(new Item(2L, "First", "Description", true, owner, null));
        repository.save(new Item(3L, "Foreign", "Description", true,
                new User(2L, "Other", "other@example.com"), null));

        List<Item> items = repository.findAllByOwnerId(1L).stream().toList();

        assertEquals(List.of(2L, 9L), items.stream().map(Item::getId).toList());
    }

    @Test
    void findAllByRequestShouldReturnLinkedItemsOnly() {
        repository.save(new Item(1L, "Drill", "Power drill", true, owner, request));
        repository.save(new Item(2L, "Saw", "Hand saw", true, owner, null));

        assertEquals(1, repository.findAllByRequestId(7L).size());
    }

    @Test
    void searchShouldReturnAvailableItemsMatchingNameOrDescription() {
        repository.save(new Item(1L, "Drill", "Power tool", true, owner, null));
        repository.save(new Item(2L, "Saw", "Drill accessory", true, owner, null));
        repository.save(new Item(3L, "Unavailable drill", "Hidden", false, owner, null));

        assertEquals(2, repository.search("drill").size());
    }
}
