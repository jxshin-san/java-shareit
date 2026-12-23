package ru.practicum.shareit;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import ru.practicum.shareit.booking.*;
import ru.practicum.shareit.booking.BookingController;
import ru.practicum.shareit.booking.BookingService;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.exception.ConflictException;
import ru.practicum.shareit.exception.ErrorHandler;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.item.*;
import ru.practicum.shareit.item.ItemController;
import ru.practicum.shareit.item.ItemRepository;
import ru.practicum.shareit.item.ItemService;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.item.model.Item;
import ru.practicum.shareit.request.*;
import ru.practicum.shareit.request.ItemRequest;
import ru.practicum.shareit.request.ItemRequestController;
import ru.practicum.shareit.request.ItemRequestRepository;
import ru.practicum.shareit.request.ItemRequestService;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.user.*;
import ru.practicum.shareit.user.User;
import ru.practicum.shareit.user.UserController;
import ru.practicum.shareit.user.UserRepository;
import ru.practicum.shareit.user.UserService;
import ru.practicum.shareit.user.dto.UserDto;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class BookingServiceImplTest {
    @Mock
    private BookingRepository bookingRepository;
    @Mock
    private ItemRepository itemRepository;
    @Mock
    private UserRepository userRepository;

    private BookingServiceImpl service;
    private User owner;
    private User booker;
    private Item item;

    @BeforeEach
    void setUp() {
        service = new BookingServiceImpl(bookingRepository, itemRepository, userRepository);
        owner = new User(1L, "Owner", "owner@example.com");
        booker = new User(2L, "Booker", "booker@example.com");
        item = new Item(10L, "Drill", "Power drill", true, owner, null);
    }

    @Test
    void createShouldSaveWaitingBooking() {
        LocalDateTime start = LocalDateTime.now().plusDays(1);
        LocalDateTime end = start.plusDays(1);
        when(userRepository.findById(2L)).thenReturn(Optional.of(booker));
        when(itemRepository.findById(10L)).thenReturn(Optional.of(item));
        when(bookingRepository.save(any(Booking.class))).thenAnswer(invocation -> {
            Booking booking = invocation.getArgument(0);
            booking.setId(100L);
            return booking;
        });

        BookingDto result = service.create(2L, new BookingDto(null, start, end, 10L, null, null));

        assertEquals(100L, result.getId());
        assertEquals("WAITING", result.getStatus());
        assertEquals(2L, result.getBookerId());
    }

    @Test
    void createShouldRejectBookingOwnItem() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(itemRepository.findById(10L)).thenReturn(Optional.of(item));

        assertThrows(ConflictException.class, () -> service.create(1L,
                new BookingDto(null, LocalDateTime.now().plusDays(1),
                        LocalDateTime.now().plusDays(2), 10L, null, null)));
    }

    @Test
    void createShouldRejectUnavailableItem() {
        item.setAvailable(false);
        when(userRepository.findById(2L)).thenReturn(Optional.of(booker));
        when(itemRepository.findById(10L)).thenReturn(Optional.of(item));

        assertThrows(ConflictException.class, () -> service.create(2L,
                new BookingDto(null, LocalDateTime.now().plusDays(1),
                        LocalDateTime.now().plusDays(2), 10L, null, null)));
    }

    @Test
    void createShouldRejectInvalidPeriod() {
        when(userRepository.findById(2L)).thenReturn(Optional.of(booker));
        when(itemRepository.findById(10L)).thenReturn(Optional.of(item));
        LocalDateTime start = LocalDateTime.now().plusDays(2);

        assertThrows(IllegalArgumentException.class, () -> service.create(2L,
                new BookingDto(null, start, start.minusDays(1), 10L, null, null)));
    }

    @Test
    void approveShouldChangeWaitingStatus() {
        Booking booking = new Booking(100L, LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(2), item, booker, BookingStatus.WAITING);
        when(bookingRepository.find(100L)).thenReturn(Optional.of(booking));
        when(bookingRepository.save(booking)).thenReturn(booking);

        BookingDto result = service.approve(1L, 100L, true);

        assertEquals("APPROVED", result.getStatus());
    }

    @Test
    void approveShouldRejectNonOwner() {
        Booking booking = new Booking(100L, LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(2), item, booker, BookingStatus.WAITING);
        when(bookingRepository.find(100L)).thenReturn(Optional.of(booking));

        assertThrows(NotFoundException.class, () -> service.approve(2L, 100L, true));
    }

    @Test
    void getShouldAllowBookerAndOwnerOnly() {
        Booking booking = new Booking(100L, LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(2), item, booker, BookingStatus.WAITING);
        when(bookingRepository.find(100L)).thenReturn(Optional.of(booking));

        assertEquals(100L, service.get(2L, 100L).getId());
        assertEquals(100L, service.get(1L, 100L).getId());
        assertThrows(NotFoundException.class, () -> service.get(3L, 100L));
    }

    @Test
    void byBookerShouldFilterBookingsAndRejectUnknownState() {
        Booking booking = new Booking(100L, LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(2), item, booker, BookingStatus.WAITING);
        when(userRepository.findById(2L)).thenReturn(Optional.of(booker));
        when(bookingRepository.all()).thenReturn(List.of(booking));

        assertEquals(1, service.byBooker(2L, "WAITING").size());
        assertThrows(IllegalArgumentException.class, () -> service.byBooker(2L, "INVALID"));
    }

    @Test
    void byOwnerShouldReturnBookingsForItemsOwnedByUser() {
        Booking booking = new Booking(100L, LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(2), item, booker, BookingStatus.WAITING);
        when(userRepository.findById(1L)).thenReturn(Optional.of(owner));
        when(bookingRepository.all()).thenReturn(List.of(booking));

        assertEquals(1, service.byOwner(1L, "ALL").size());
    }

    @Test
    void getShouldFailWhenBookingDoesNotExist() {
        when(bookingRepository.find(404L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.get(2L, 404L));
    }

}

// Tests from InMemoryBookingRepositoryTest.java
class InMemoryBookingRepositoryTest {
    private InMemoryBookingRepository repository;

    @BeforeEach
    void setUp() {
        repository = new InMemoryBookingRepository();
    }

    @Test
    void saveShouldAssignIdAndFindBooking() {
        Booking booking = new Booking(null, LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(2), null, null, BookingStatus.WAITING);

        repository.save(booking);

        assertEquals(1L, booking.getId());
        assertTrue(repository.find(booking.getId()).isPresent());
    }

    @Test
    void allShouldReturnSavedBookings() {
        repository.save(new Booking(null, LocalDateTime.now().plusDays(1),
                LocalDateTime.now().plusDays(2), null, null, BookingStatus.WAITING));

        assertEquals(1, repository.all().size());
    }
}

// Tests from ControllerValidationTest.java
class ControllerValidationTest {
    private MockMvc userMvc;
    private MockMvc itemMvc;
    private MockMvc bookingMvc;
    private MockMvc requestMvc;

    @BeforeEach
    void setUp() {
        UserService userService = mock(UserService.class);
        ItemService itemService = mock(ItemService.class);
        BookingService bookingService = mock(BookingService.class);
        ItemRequestService requestService = mock(ItemRequestService.class);
        userMvc = MockMvcBuilders.standaloneSetup(new UserController(userService))
                .setControllerAdvice(new ErrorHandler())
                .build();
        itemMvc = MockMvcBuilders.standaloneSetup(new ItemController(itemService))
                .setControllerAdvice(new ErrorHandler())
                .build();
        bookingMvc = MockMvcBuilders.standaloneSetup(new BookingController(bookingService))
                .setControllerAdvice(new ErrorHandler())
                .build();
        requestMvc = MockMvcBuilders.standaloneSetup(new ItemRequestController(requestService))
                .setControllerAdvice(new ErrorHandler())
                .build();
    }

    @Test
    void userCreateShouldRequireNameAndValidEmail() throws Exception {
        userMvc.perform(post("/users")
                        .contentType("application/json")
                        .content("{\"name\":\" \",\"email\":\"invalid-email\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void userPatchShouldAllowOmittedFields() throws Exception {
        userMvc.perform(patch("/users/1")
                        .contentType("application/json")
                        .content("{\"name\":\"Alex\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void itemCreateShouldRequireNameDescriptionAndAvailability() throws Exception {
        itemMvc.perform(post("/items")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType("application/json")
                        .content("{\"name\":\" \",\"description\":\" \",\"available\":null}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void bookingCreateShouldRequireDatesAndItemId() throws Exception {
        bookingMvc.perform(post("/bookings")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void itemRequestCreateShouldRequireDescription() throws Exception {
        requestMvc.perform(post("/requests")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType("application/json")
                        .content("{\"description\":\" \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void itemPatchShouldAllowOmittedFields() throws Exception {
        itemMvc.perform(patch("/items/1")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType("application/json")
                        .content("{\"available\":false}"))
                .andExpect(status().isOk());
    }
}

// Tests from InMemoryItemRepositoryTest.java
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

// Tests from ItemServiceImplTest.java
@ExtendWith(MockitoExtension.class)
class ItemServiceImplTest {
    @Mock
    private ItemRepository itemRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ItemRequestRepository requestRepository;

    private ItemServiceImpl service;
    private User owner;

    @BeforeEach
    void setUp() {
        service = new ItemServiceImpl(itemRepository, userRepository, requestRepository);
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

// Tests from InMemoryItemRequestRepositoryTest.java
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

// Tests from ItemRequestServiceImplTest.java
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
        when(requestRepository.all()).thenReturn(List.of(own, foreign));
        when(itemRepository.findAllByRequestId(1L)).thenReturn(List.of());

        assertEquals(1, service.getOwn(1L).size());
    }

    @Test
    void getAllShouldExcludeOwnRequestsAndApplyPagination() {
        ItemRequest newest = request(2L, otherUser, LocalDateTime.now());
        ItemRequest older = request(3L, otherUser, LocalDateTime.now().minusDays(1));
        ItemRequest own = request(1L, requester, LocalDateTime.now().plusDays(1));
        when(userRepository.findById(1L)).thenReturn(Optional.of(requester));
        when(requestRepository.all()).thenReturn(List.of(older, own, newest));
        when(itemRepository.findAllByRequestId(2L)).thenReturn(List.of());

        assertEquals(1, service.getAll(1L, 0, 1).size());
        assertEquals(2L, service.getAll(1L, 0, 1).get(0).getId());
    }


    @Test
    void requestDtoShouldContainItemsCreatedForRequest() {
        ItemRequest request = request(5L, otherUser, LocalDateTime.now());
        Item item = new Item(11L, "Drill", "Power drill", true, requester, request);
        when(userRepository.findById(1L)).thenReturn(Optional.of(requester));
        when(requestRepository.all()).thenReturn(List.of(request));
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

    private ItemRequest request(long id, User requestor, LocalDateTime created) {
        ItemRequest request = new ItemRequest();
        request.setId(id);
        request.setRequestor(requestor);
        request.setDescription("Need an item");
        request.setCreated(created);
        return request;
    }
}

// Tests from ShareItTests.java
@SpringBootTest
class ShareItTests {
    @Test
    void contextLoads() {
    }
}

// Tests from InMemoryUserRepositoryTest.java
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

// Tests from UserServiceImplTest.java
@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {
    @Mock
    private UserRepository repository;

    private UserServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new UserServiceImpl(repository);
    }

    @Test
    void createShouldSaveUser() {
        User user = new User(1L, "Alex", "alex@example.com");
        when(repository.existsByEmail("alex@example.com")).thenReturn(false);
        when(repository.save(any(User.class))).thenReturn(user);

        UserDto result = service.create(new UserDto(null, "Alex", "alex@example.com"));

        assertEquals(1L, result.getId());
        assertEquals("Alex", result.getName());
        verify(repository).save(any(User.class));
    }

    @Test
    void createShouldRejectDuplicateEmail() {
        when(repository.existsByEmail("alex@example.com")).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> service.create(new UserDto(null, "Alex", "alex@example.com")));
    }

    @Test
    void updateShouldChangeOnlyProvidedFields() {
        User user = new User(1L, "Alex", "alex@example.com");
        when(repository.findById(1L)).thenReturn(Optional.of(user));
        when(repository.save(user)).thenReturn(user);

        UserDto result = service.update(1L, new UserDto(null, "Alexander", null));

        assertEquals("Alexander", result.getName());
        assertEquals("alex@example.com", result.getEmail());
    }

    @Test
    void updateShouldRejectEmailUsedByAnotherUser() {
        when(repository.findById(1L)).thenReturn(Optional.of(new User(1L, "Alex", "a@example.com")));
        when(repository.existsByEmailAndIdNot("taken@example.com", 1L)).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> service.update(1L, new UserDto(null, null, "taken@example.com")));
    }

    @Test
    void updateShouldRejectBlankName() {
        when(repository.findById(1L)).thenReturn(Optional.of(new User(1L, "Alex", "a@example.com")));

        assertThrows(IllegalArgumentException.class,
                () -> service.update(1L, new UserDto(null, " ", null)));
    }

    @Test
    void updateShouldRejectInvalidEmail() {
        when(repository.findById(1L)).thenReturn(Optional.of(new User(1L, "Alex", "a@example.com")));

        assertThrows(IllegalArgumentException.class,
                () -> service.update(1L, new UserDto(null, null, "not-an-email")));
    }

    @Test
    void getShouldReturnUser() {
        User user = new User(1L, "Alex", "alex@example.com");
        when(repository.findById(1L)).thenReturn(Optional.of(user));

        assertEquals("Alex", service.get(1L).getName());
    }

    @Test
    void getShouldFailForMissingUser() {
        when(repository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.get(404L));
    }

    @Test
    void getAllShouldReturnAllUsers() {
        when(repository.findAll()).thenReturn(List.of(new User(1L, "Alex", "alex@example.com")));

        assertEquals(1, service.getAll().size());
    }

    @Test
    void deleteShouldRemoveExistingUser() {
        when(repository.findById(1L)).thenReturn(Optional.of(new User(1L, "Alex", "alex@example.com")));

        service.delete(1L);

        verify(repository).deleteById(1L);
    }

    @Test
    void deleteShouldFailForMissingUser() {
        when(repository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.delete(404L));
    }
}
