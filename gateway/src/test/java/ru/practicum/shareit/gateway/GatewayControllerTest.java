package ru.practicum.shareit.gateway;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.MethodValidationInterceptor;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GatewayControllerTest {
    private BaseClient client;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        client = mock(BaseClient.class);

        ProxyFactory proxyFactory = new ProxyFactory(new GatewayController(client));
        proxyFactory.addAdvice(new MethodValidationInterceptor());

        mvc = MockMvcBuilders.standaloneSetup(proxyFactory.getProxy())
                .setControllerAdvice(new GatewayErrorHandler())
                .build();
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
        mvc.perform(post("/requests")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType("application/json")
                        .content("{\"description\":\" \"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(client);
    }

    @Test
    void invalidBookingDatesShouldNotReachServer() throws Exception {
        mvc.perform(post("/bookings")
                        .header("X-Sharer-User-Id", 1L)
                        .contentType("application/json")
                        .content("{\"itemId\":1,\"start\":\"2099-12-03T10:00:00\",\"end\":\"2099-12-02T10:00:00\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(client);
    }

    @Test
    void invalidStateShouldNotReachServer() throws Exception {
        mvc.perform(get("/bookings")
                        .header("X-Sharer-User-Id", 1L)
                        .param("state", "INVALID"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(client);
    }

    @Test
    void invalidUserUpdateShouldNotReachServer() throws Exception {
        mvc.perform(patch("/users/1")
                        .contentType("application/json")
                        .content("{\"email\":\"invalid\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(client);
    }
}