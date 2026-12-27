package ru.practicum.shareit.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestTemplate;

@Component
public class BaseClient {
    private static final String USER_HEADER = "X-Sharer-User-Id";

    private final RestTemplate restTemplate;
    private final String serverUrl;

    public BaseClient(RestTemplate restTemplate,
                      @Value("${shareit-server.url}") String serverUrl) {
        this.restTemplate = restTemplate;
        this.serverUrl = serverUrl.endsWith("/")
                ? serverUrl.substring(0, serverUrl.length() - 1)
                : serverUrl;
    }

    public ResponseEntity<Object> exchange(HttpMethod method, String path, Long userId, Object body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (userId != null) {
            headers.set(USER_HEADER, userId.toString());
        }
        HttpEntity<Object> request = new HttpEntity<>(body, headers);
        try {
            return restTemplate.exchange(serverUrl + path, method, request, Object.class);
        } catch (RestClientResponseException exception) {
            HttpHeaders responseHeaders = new HttpHeaders();
            responseHeaders.setContentType(MediaType.APPLICATION_JSON);
            return new ResponseEntity<>(exception.getResponseBodyAsString(),
                    responseHeaders, exception.getStatusCode());
        }
    }
}
