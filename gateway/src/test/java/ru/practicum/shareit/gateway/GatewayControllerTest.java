package ru.practicum.shareit.gateway;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GatewayControllerTest {
    private BaseClient client;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        client = mock(BaseClient.class);
        mvc = MockMvcBuilders.standaloneSetup(new GatewayController(client)).build();
    }

    @Test
    void requestByIdShouldBeForwardedToServer() throws Exception {
        when(client.exchange(HttpMethod.GET, "/requests/12", null, null))
                .thenReturn(ResponseEntity.ok((Object) null));

        mvc.perform(get("/requests/12"))
                .andExpect(status().isOk());

        verify(client).exchange(HttpMethod.GET, "/requests/12", null, null);
    }

    @Test
    void requestCreationShouldValidateDescriptionBeforeForwarding() throws Exception {
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/requests")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType("application/json")
                        .content("{\"description\":\" \"}"))
                .andExpect(status().isBadRequest());
    }
}
