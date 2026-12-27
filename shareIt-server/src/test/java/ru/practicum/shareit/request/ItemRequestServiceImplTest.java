package ru.practicum.shareit.request;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.springframework.data.domain.Pageable;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.ItemRepository;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ItemRequestServiceImplTest {
    @Mock
    private ItemRequestRepository requestRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ItemRepository itemRepository;

    private ItemRequestServiceImpl service;
    private User requester;
    private User otherUser;

    @BeforeEach
    void setUp() {
        service = new ItemRequestServiceImpl(requestRepository, userRepository, itemRepository);
        requester = new User(1L, "Requester", "requester@example.com");
        otherUser = new User(2L, "Other", "other@example.com");
    }

    @Test
    void createShouldSaveRequest() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(requester));
        when(requestRepository.save(org.mockito.ArgumentMatchers.any(ItemRequest.class)))
                .thenAnswer(invocation -> {
                    ItemRequest request = invocation.getArgument(0);
                    request.setId(10L);
                    return request;
                });
        when(itemRepository.findAllByRequestId(10L)).thenReturn(List.of());

        ItemRequestDto result = service.create(1L, "Need a drill");

        assertEquals(10L, result.getId());
        assertEquals("Need a drill", result.getDescription());
        org.junit.jupiter.api.Assertions.assertNotNull(result.getCreated());
    }

    @Test
    void createShouldRejectBlankDescription() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(requester));

        assertThrows(IllegalArgumentException.class, () -> service.create(1L, " "));
    }

    @Test
    void createShouldRejectUnknownUser() {
        when(userRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.create(404L, "Need a drill"));
    }

    @Test
    void getOwnShouldReturnOnlyRequestsOfUser() {
        ItemRequest own = request(1L, requester, LocalDateTime.now());
        ItemRequest foreign = request(2L, otherUser, LocalDateTime.now().minusDays(1));
        when(userRepository.findById(1L)).thenReturn(Optional.of(requester));
        when(requestRepository.findAllByRequestor_IdOrderByCreatedDesc(1L)).thenReturn(List.of(own));
        when(itemRepository.findAllByRequestId(1L)).thenReturn(List.of());

        assertEquals(1, service.getOwn(1L).size());
    }

    @Test
    void getAllShouldExcludeOwnRequestsAndApplyPagination() {
        ItemRequest newest = request(2L, otherUser, LocalDateTime.now());
        ItemRequest older = request(3L, otherUser, LocalDateTime.now().minusDays(1));
        ItemRequest own = request(1L, requester, LocalDateTime.now().plusDays(1));
        when(userRepository.findById(1L)).thenReturn(Optional.of(requester));
        when(requestRepository.findAllByRequestor_IdNotOrderByCreatedDesc(org.mockito.ArgumentMatchers.eq(1L), org.mockito.ArgumentMatchers.any(Pageable.class)))
                .thenReturn(List.of(newest, older));
        when(itemRepository.findAllByRequestId(2L)).thenReturn(List.of());

        assertEquals(1, service.getAll(1L, 0, 1).size());
        assertEquals(2L, service.getAll(1L, 0, 1).get(0).getId());
    }


    @Test
    void requestDtoShouldContainItemsCreatedForRequest() {
        ItemRequest request = request(5L, otherUser, LocalDateTime.now());
        Item item = new Item(11L, "Drill", "Power drill", true, requester, request);
        when(userRepository.findById(1L)).thenReturn(Optional.of(requester));
        when(requestRepository.findAllByRequestor_IdNotOrderByCreatedDesc(org.mockito.ArgumentMatchers.eq(1L), org.mockito.ArgumentMatchers.any(Pageable.class)))
                .thenReturn(List.of(request));
        when(itemRepository.findAllByRequestId(5L)).thenReturn(List.of(item));

        ItemRequestDto dto = service.getAll(1L, 0, 10).get(0);

        assertEquals(1, dto.getItems().size());
        assertEquals(11L, dto.getItems().get(0).getId());
    }

    @Test
    void getAllShouldRejectInvalidPagination() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(requester));

        assertThrows(IllegalArgumentException.class, () -> service.getAll(1L, -1, 10));
        assertThrows(IllegalArgumentException.class, () -> service.getAll(1L, 0, 0));
    }


    @Test
    void getByIdShouldReturnRequestWithCompactItemData() {
        ItemRequest request = request(5L, otherUser, LocalDateTime.now());
        Item item = new Item(11L, "Drill", "Power drill", true, requester, request);
        when(requestRepository.findById(5L)).thenReturn(Optional.of(request));
        when(itemRepository.findAllByRequestId(5L)).thenReturn(List.of(item));

        ItemRequestDto dto = service.getById(5L);

        assertEquals(5L, dto.getId());
        assertEquals(1, dto.getItems().size());
        assertEquals(11L, dto.getItems().get(0).getId());
        assertEquals("Drill", dto.getItems().get(0).getName());
        assertEquals(1L, dto.getItems().get(0).getOwnerId());
    }

    @Test
    void getByIdShouldFailWhenRequestDoesNotExist() {
        when(requestRepository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.getById(404L));
    }

    private ItemRequest request(long id, User requestor, LocalDateTime created) {
        ItemRequest request = new ItemRequest();
        request.setId(id);
        request.setRequestor(requestor);
        request.setDescription("Need an item");
        request.setCreated(created);
        return request;
    }
}
