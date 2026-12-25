package ru.practicum.shareit.user;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.practicum.shareit.exception.ConflictException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.user.dto.UserDto;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceImplTest {
    @Mock
    private UserRepository repository;

    private UserServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new UserServiceImpl(repository);
    }

    @Test
    void createShouldSaveUser() {
        User user = new User(1L, "Alex", "alex@example.com");
        when(repository.existsByEmail("alex@example.com")).thenReturn(false);
        when(repository.save(any(User.class))).thenReturn(user);

        UserDto result = service.create(new UserDto(null, "Alex", "alex@example.com"));

        assertEquals(1L, result.getId());
        assertEquals("Alex", result.getName());
        verify(repository).save(any(User.class));
    }

    @Test
    void createShouldRejectDuplicateEmail() {
        when(repository.existsByEmail("alex@example.com")).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> service.create(new UserDto(null, "Alex", "alex@example.com")));
    }

    @Test
    void updateShouldChangeOnlyProvidedFields() {
        User user = new User(1L, "Alex", "alex@example.com");
        when(repository.findById(1L)).thenReturn(Optional.of(user));
        when(repository.save(user)).thenReturn(user);

        UserDto result = service.update(1L, new UserDto(null, "Alexander", null));

        assertEquals("Alexander", result.getName());
        assertEquals("alex@example.com", result.getEmail());
    }

    @Test
    void updateShouldRejectEmailUsedByAnotherUser() {
        when(repository.findById(1L)).thenReturn(Optional.of(new User(1L, "Alex", "a@example.com")));
        when(repository.existsByEmailAndIdNot("taken@example.com", 1L)).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> service.update(1L, new UserDto(null, null, "taken@example.com")));
    }

    @Test
    void updateShouldRejectBlankName() {
        when(repository.findById(1L)).thenReturn(Optional.of(new User(1L, "Alex", "a@example.com")));

        assertThrows(IllegalArgumentException.class,
                () -> service.update(1L, new UserDto(null, " ", null)));
    }

    @Test
    void updateShouldRejectInvalidEmail() {
        when(repository.findById(1L)).thenReturn(Optional.of(new User(1L, "Alex", "a@example.com")));

        assertThrows(IllegalArgumentException.class,
                () -> service.update(1L, new UserDto(null, null, "not-an-email")));
    }

    @Test
    void getShouldReturnUser() {
        User user = new User(1L, "Alex", "alex@example.com");
        when(repository.findById(1L)).thenReturn(Optional.of(user));

        assertEquals("Alex", service.get(1L).getName());
    }

    @Test
    void getShouldFailForMissingUser() {
        when(repository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.get(404L));
    }

    @Test
    void getAllShouldReturnAllUsers() {
        when(repository.findAll()).thenReturn(List.of(new User(1L, "Alex", "alex@example.com")));

        assertEquals(1, service.getAll().size());
    }

    @Test
    void deleteShouldRemoveExistingUser() {
        when(repository.findById(1L)).thenReturn(Optional.of(new User(1L, "Alex", "alex@example.com")));

        service.delete(1L);

        verify(repository).deleteById(1L);
    }

    @Test
    void deleteShouldFailForMissingUser() {
        when(repository.findById(404L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.delete(404L));
    }
}
