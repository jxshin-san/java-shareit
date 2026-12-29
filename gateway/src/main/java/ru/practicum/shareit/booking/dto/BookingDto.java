package ru.practicum.shareit.booking.dto;

import java.time.LocalDateTime;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Future;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import ru.practicum.shareit.item.dto.ItemDto;
import ru.practicum.shareit.user.dto.UserDto;
import ru.practicum.shareit.validation.OnCreate;

@Getter
@Setter
@NoArgsConstructor
public class BookingDto {
    private Long id;
    @NotNull(groups = OnCreate.class)
    @Future(groups = OnCreate.class)
    private LocalDateTime start;
    @NotNull(groups = OnCreate.class)
    private LocalDateTime end;
    @NotNull(groups = OnCreate.class)
    private Long itemId;
    private Long bookerId;
    private String status;
    private ItemDto item;
    private UserDto booker;

    @AssertTrue(message = "Некорректный период бронирования", groups = OnCreate.class)
    public boolean isPeriodValid() {
        return start == null || end == null || start.isBefore(end);
    }

    public BookingDto(Long id, LocalDateTime start, LocalDateTime end, Long itemId, Long bookerId, String status) {
        this.id = id;
        this.start = start;
        this.end = end;
        this.itemId = itemId;
        this.bookerId = bookerId;
        this.status = status;
    }
}
