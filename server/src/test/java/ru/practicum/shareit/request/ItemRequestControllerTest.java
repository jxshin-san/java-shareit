package ru.practicum.shareit.request;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import ru.practicum.shareit.exception.ErrorHandler;
import ru.practicum.shareit.request.dto.ItemRequestDto;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ItemRequestControllerTest {
    private ItemRequestService service;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        service = mock(ItemRequestService.class);
        mvc = MockMvcBuilders.standaloneSetup(new ItemRequestController(service))
                .setControllerAdvice(new ErrorHandler())
                .build();
    }

    @Test
    void createShouldReturnCreatedRequest() throws Exception {
        ItemRequestDto dto = new ItemRequestDto(5L, "Need a drill", LocalDateTime.now(), List.of());
        when(service.create(1L, "Need a drill")).thenReturn(dto);

        mvc.perform(post("/requests")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType("application/json")
                        .content("{\"description\":\"Need a drill\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5L))
                .andExpect(jsonPath("$.description").value("Need a drill"));
        verify(service).create(1L, "Need a drill");
    }

    @Test
    void getOwnShouldReturnRequestsForCurrentUser() throws Exception {
        when(service.getOwn(1L)).thenReturn(List.of());

        mvc.perform(get("/requests").header("X-Sharer-User-Id", 1L))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
        verify(service).getOwn(1L);
    }

    @Test
    void getAllShouldPassPagination() throws Exception {
        when(service.getAll(1L, 5, 20)).thenReturn(List.of());

        mvc.perform(get("/requests/all").header("X-Sharer-User-Id", 1L)
                        .param("from", "5").param("size", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
        verify(service).getAll(1L, 5, 20);
    }

    @Test
    void getByIdShouldReturnRequestForAnyUser() throws Exception {
        ItemRequestDto dto = new ItemRequestDto(5L, "Need a drill", LocalDateTime.now(), List.of());
        when(service.getById(5L)).thenReturn(dto);

        mvc.perform(get("/requests/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5L));
        verify(service).getById(5L);
    }

    @Test
    void createShouldRejectBlankDescription() throws Exception {
        mvc.perform(post("/requests")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType("application/json")
                        .content("{\"description\":\" \"}"))
                .andExpect(status().isBadRequest());
    }
}
