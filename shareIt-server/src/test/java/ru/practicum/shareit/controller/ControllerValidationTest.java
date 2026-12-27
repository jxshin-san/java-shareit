package ru.practicum.shareit.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import ru.practicum.shareit.booking.BookingController;
import ru.practicum.shareit.booking.BookingService;
import ru.practicum.shareit.exception.ErrorHandler;
import ru.practicum.shareit.item.ItemController;
import ru.practicum.shareit.item.ItemService;
import ru.practicum.shareit.user.UserController;
import ru.practicum.shareit.request.ItemRequestController;
import ru.practicum.shareit.request.ItemRequestService;
import ru.practicum.shareit.user.UserService;

import static org.mockito.Mockito.mock;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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
