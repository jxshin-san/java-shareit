package ru.practicum.shareit.item.dto;

import java.util.List;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import ru.practicum.shareit.validation.OnCreate;
import ru.practicum.shareit.validation.OnUpdate;

@Getter
@Setter
@NoArgsConstructor
public class ItemDto {
    private Long id;
    @NotBlank(groups = OnCreate.class)
    @Pattern(regexp = "(?s).*\\S.*", groups = OnUpdate.class)
    private String name;
    @NotBlank(groups = OnCreate.class)
    @Pattern(regexp = "(?s).*\\S.*", groups = OnUpdate.class)
    private String description;
    @NotNull(groups = OnCreate.class)
    private Boolean available;
    private Long requestId;
    private ru.practicum.shareit.booking.dto.BookingShortDto lastBooking;
    private ru.practicum.shareit.booking.dto.BookingShortDto nextBooking;
    private List<CommentDto> comments;

    public ItemDto(Long id, String name, String description, Boolean available, Long requestId) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.available = available; this.requestId = requestId;
    }
}
