package ru.practicum.shareit.booking.dto;

import java.time.LocalDateTime;
import jakarta.validation.constraints.NotNull;
import ru.practicum.shareit.validation.OnCreate;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class BookingDto {
    private Long id;
    @NotNull(groups = OnCreate.class)
    private LocalDateTime start;
    @NotNull(groups = OnCreate.class)
    private LocalDateTime end;
    @NotNull(groups = OnCreate.class)
    private Long itemId;
    private Long bookerId;
    private String status;
}
