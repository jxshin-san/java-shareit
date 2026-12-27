package ru.practicum.shareit.item;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.request.ItemRequestRepository;
import ru.practicum.shareit.request.ItemRequest;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.booking.BookingRepository;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ItemServiceImplTest {
    @Mock
    private ItemRepository itemRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ItemRequestRepository requestRepository;
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private CommentRepository commentRepository;

    private ItemServiceImpl service;
    private User owner;

    @BeforeEach
    void setUp() {
        service = new ItemServiceImpl(itemRepository, userRepository, requestRepository,
                bookingRepository, commentRepository);
        owner = new User(1L, "Owner", "owner@example.com");
    }

    @Test
    void createShouldPreserveAvailableValue() {
        ItemDto dto = new ItemDto(null, "Drill", "Power drill", true, null);
        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(itemRepository.save(any(Item.class))).thenAnswer(invocation -> {
            Item item = invocation.getArgument(0);
            item.setId(10L);
            return item;
        });

        ItemDto result = service.create(1L, dto);

        assertEquals(10L, result.getId());
        assertEquals(true, result.getAvailable());
        verify(itemRepository).save(any(Item.class));
    }


    @Test
    void createShouldAttachItemToRequest() {
        ItemRequest request = new ItemRequest(7L, "Need a drill", owner, null);
        ItemDto dto = new ItemDto(null, "Drill", "Power drill", true, 7L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(requestRepository.findById(7L)).thenReturn(Optional.of(request));
        when(itemRepository.save(any(Item.class))).thenAnswer(invocation -> {
            Item item = invocation.getArgument(0);
            item.setId(10L);
            return item;
        });

        ItemDto result = service.create(1L, dto);

        assertEquals(7L, result.getRequestId());
    }

    @Test
    void createShouldFailWhenRequestDoesNotExist() {
        ItemDto dto = new ItemDto(null, "Drill", "Power drill", true, 99L);
        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(requestRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.create(1L, dto));
    }

    @Test
    void updateShouldRejectBlankName() {
        Item item = new Item(10L, "Drill", "Power drill", true, owner, null);
        when(itemRepository.findById(10L)).thenReturn(Optional.of(item));

        assertThrows(IllegalArgumentException.class,
                () -> service.update(1L, 10L, new ItemDto(null, " ", null, null, null)));
    }

    @Test
    void updateShouldRejectBlankDescription() {
        Item item = new Item(10L, "Drill", "Power drill", true, owner, null);
        when(itemRepository.findById(10L)).thenReturn(Optional.of(item));

        assertThrows(IllegalArgumentException.class,
                () -> service.update(1L, 10L, new ItemDto(null, null, " ", null, null)));
    }

    @Test
    void createShouldFailWhenOwnerDoesNotExist() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> service.create(1L, new ItemDto(null, "Drill", "Power drill", true, null)));
    }

    @Test
    void updateShouldChangeOnlyProvidedFields() {
        Item item = new Item(10L, "Old name", "Old description", true, owner, null);
        when(itemRepository.findById(10L)).thenReturn(Optional.of(item));
        when(itemRepository.save(item)).thenReturn(item);

        ItemDto result = service.update(1L, 10L, new ItemDto(null, "New name", null, false, null));

        assertEquals("New name", result.getName());
        assertEquals("Old description", result.getDescription());
        assertEquals(false, result.getAvailable());
    }

    @Test
    void updateShouldFailForNonOwner() {
        Item item = new Item(10L, "Drill", "Power drill", true, owner, null);
        when(itemRepository.findById(10L)).thenReturn(Optional.of(item));

        assertThrows(NotFoundException.class,
                () -> service.update(2L, 10L, new ItemDto(null, "Changed", null, null, null)));
    }

    @Test
    void getShouldReturnExistingItem() {
        Item item = new Item(10L, "Drill", "Power drill", true, owner, null);
        when(itemRepository.findById(10L)).thenReturn(Optional.of(item));

        ItemDto result = service.get(10L);

        assertEquals("Drill", result.getName());
        assertNotNull(result);
    }

    @Test
    void getAllShouldRequireExistingUser() {
        when(userRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.getAll(1L));
    }

    @Test
    void getAllShouldReturnOwnersItems() {
        Item item = new Item(10L, "Drill", "Power drill", true, owner, null);
        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(itemRepository.findAllByOwnerId(1L)).thenReturn(List.of(item));

        assertEquals(1, service.getAll(1L).size());
    }

    @Test
    void searchShouldReturnEmptyForBlankQuery() {
        assertEquals(List.of(), service.search("   "));
    }

    @Test
    void getShouldFailWhenItemDoesNotExist() {
        when(itemRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.get(404L));
    }

    @Test
    void searchShouldReturnMatchingItems() {
        Item item = new Item(10L, "Drill", "Power drill", true, owner, null);
        when(itemRepository.search("drill")).thenReturn(List.of(item));

        assertEquals(1, service.search(" drill ").size());
    }

}
