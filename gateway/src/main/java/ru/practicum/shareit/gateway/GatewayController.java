package ru.practicum.shareit.gateway;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;
import ru.practicum.shareit.booking.dto.BookingDto;
import ru.practicum.shareit.item.dto.CommentDto;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.user.dto.UserDto;
import ru.practicum.shareit.validation.OnCreate;
import ru.practicum.shareit.validation.OnUpdate;

@RestController
@Validated
@RequestMapping
public class GatewayController {
    private static final String USER_HEADER = "X-Sharer-User-Id";
    private final BaseClient client;

    public GatewayController(BaseClient client) {
        this.client = client;
    }

    @PostMapping("/users")
    public ResponseEntity<Object> createUser(
            @Validated(OnCreate.class) @RequestBody UserDto dto) {
        return client.exchange(HttpMethod.POST, "/users", null, dto);
    }

    @PatchMapping("/users/{userId}")
    public ResponseEntity<Object> updateUser(@PathVariable long userId, @Validated(OnUpdate.class) @RequestBody UserDto dto) {
        return client.exchange(HttpMethod.PATCH, "/users/" + userId, null, dto);
    }

    @GetMapping("/users/{userId}")
    public ResponseEntity<Object> getUser(@PathVariable long userId) {
        return client.exchange(HttpMethod.GET, "/users/" + userId, null, null);
    }

    @GetMapping("/users")
    public ResponseEntity<Object> getUsers() {
        return client.exchange(HttpMethod.GET, "/users", null, null);
    }

    @DeleteMapping("/users/{userId}")
    public ResponseEntity<Object> deleteUser(@PathVariable long userId) {
        return client.exchange(HttpMethod.DELETE, "/users/" + userId, null, null);
    }

    @PostMapping("/items")
    public ResponseEntity<Object> createItem(@RequestHeader(USER_HEADER) long userId,
            @Validated(OnCreate.class) @RequestBody ItemDto dto) {
        return client.exchange(HttpMethod.POST, "/items", userId, dto);
    }

    @PatchMapping("/items/{itemId}")
    public ResponseEntity<Object> updateItem(@RequestHeader(USER_HEADER) long userId,
            @PathVariable long itemId, @Validated(OnUpdate.class) @RequestBody ItemDto dto) {
        return client.exchange(HttpMethod.PATCH, "/items/" + itemId, userId, dto);
    }

    @GetMapping("/items/{itemId}")
    public ResponseEntity<Object> getItem(@PathVariable long itemId) {
        return client.exchange(HttpMethod.GET, "/items/" + itemId, null, null);
    }

    @GetMapping("/items")
    public ResponseEntity<Object> getItems(@RequestHeader(USER_HEADER) long userId) {
        return client.exchange(HttpMethod.GET, "/items", userId, null);
    }

    @PostMapping("/items/{itemId}/comment")
    public ResponseEntity<Object> addComment(@RequestHeader(USER_HEADER) long userId,
            @PathVariable long itemId, @Valid @RequestBody CommentDto dto) {
        return client.exchange(HttpMethod.POST, "/items/" + itemId + "/comment", userId, dto);
    }

    @GetMapping("/items/search")
    public ResponseEntity<Object> searchItems(@RequestParam String text) {
        String path = UriComponentsBuilder.fromPath("/items/search")
                .queryParam("text", text).build().encode().toUriString();
        return client.exchange(HttpMethod.GET, path, null, null);
    }

    @PostMapping("/bookings")
    public ResponseEntity<Object> createBooking(@RequestHeader(USER_HEADER) long userId,
            @Validated(OnCreate.class) @RequestBody BookingDto dto) {
        return client.exchange(HttpMethod.POST, "/bookings", userId, dto);
    }

    @PatchMapping("/bookings/{bookingId}")
    public ResponseEntity<Object> approveBooking(@RequestHeader(USER_HEADER) long userId,
            @PathVariable long bookingId, @RequestParam boolean approved) {
        String path = UriComponentsBuilder.fromPath("/bookings/" + bookingId)
                .queryParam("approved", approved).toUriString();
        return client.exchange(HttpMethod.PATCH, path, userId, null);
    }

    @GetMapping("/bookings/{bookingId}")
    public ResponseEntity<Object> getBooking(@RequestHeader(USER_HEADER) long userId,
            @PathVariable long bookingId) {
        return client.exchange(HttpMethod.GET, "/bookings/" + bookingId, userId, null);
    }

    @GetMapping("/bookings")
    public ResponseEntity<Object> getBookings(@RequestHeader(USER_HEADER) long userId,
            @RequestParam(defaultValue = "ALL") @Pattern(regexp = "(?i)ALL|PAST|CURRENT|FUTURE|WAITING|REJECTED", message = "Unknown state") String state) {
        String path = UriComponentsBuilder.fromPath("/bookings")
                .queryParam("state", state.toUpperCase(Locale.ROOT)).toUriString();
        return client.exchange(HttpMethod.GET, path, userId, null);
    }

    @GetMapping("/bookings/owner")
    public ResponseEntity<Object> getOwnerBookings(@RequestHeader(USER_HEADER) long userId,
            @RequestParam(defaultValue = "ALL") @Pattern(regexp = "(?i)ALL|PAST|CURRENT|FUTURE|WAITING|REJECTED", message = "Unknown state") String state) {
        String path = UriComponentsBuilder.fromPath("/bookings/owner")
                .queryParam("state", state.toUpperCase(Locale.ROOT)).toUriString();
        return client.exchange(HttpMethod.GET, path, userId, null);
    }

    @PostMapping("/requests")
    public ResponseEntity<Object> createRequest(@RequestHeader(USER_HEADER) long userId,
            @Valid @RequestBody ItemRequestDto dto) {
        return client.exchange(HttpMethod.POST, "/requests", userId, dto);
    }

    @GetMapping("/requests")
    public ResponseEntity<Object> getOwnRequests(@RequestHeader(USER_HEADER) long userId) {
        return client.exchange(HttpMethod.GET, "/requests", userId, null);
    }

    @GetMapping("/requests/all")
    public ResponseEntity<Object> getAllRequests(@RequestHeader(USER_HEADER) long userId,
            @RequestParam(defaultValue = "0") @Min(0) int from,
            @RequestParam(defaultValue = "10") @Positive int size) {
        String path = UriComponentsBuilder.fromPath("/requests/all")
                .queryParam("from", from).queryParam("size", size).toUriString();
        return client.exchange(HttpMethod.GET, path, userId, null);
    }

    @GetMapping("/requests/{requestId}")
    public ResponseEntity<Object> getRequest(@PathVariable long requestId) {
        return client.exchange(HttpMethod.GET, "/requests/" + requestId, null, null);
    }
}
