package ru.practicum.shareit.request;

import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.json.JsonTest;
import org.springframework.boot.test.json.JacksonTester;
import ru.practicum.shareit.request.dto.ItemRequestDto;
import ru.practicum.shareit.request.dto.ItemRequestItemDto;

import static org.assertj.core.api.Assertions.assertThat;

@JsonTest
class ItemRequestDtoJsonTest {
    @Autowired
    private JacksonTester<ItemRequestDto> json;

    @Test
    void shouldSerializeRequestAndCompactItemResponse() throws Exception {
        ItemRequestDto dto = new ItemRequestDto(7L, "Need a drill",
                LocalDateTime.of(2026, 12, 27, 10, 15),
                List.of(new ItemRequestItemDto(11L, "Drill", 3L)));

        assertThat(json.write(dto)).extractingJsonPathNumberValue("$.id").isEqualTo(7);
        assertThat(json.write(dto)).extractingJsonPathStringValue("$.created")
                .isEqualTo("2026-12-27T10:15:00");
        assertThat(json.write(dto)).extractingJsonPathNumberValue("$.items[0].id").isEqualTo(11);
        assertThat(json.write(dto)).extractingJsonPathStringValue("$.items[0].name").isEqualTo("Drill");
        assertThat(json.write(dto)).extractingJsonPathNumberValue("$.items[0].ownerId").isEqualTo(3);
    }
}
