package ru.practicum.shareit.user;

import java.util.List;
import org.springframework.stereotype.Service;
import ru.practicum.shareit.exception.ConflictException;
import ru.practicum.shareit.exception.NotFoundException;
import ru.practicum.shareit.user.dto.UserDto;

@Service
public class UserServiceImpl implements UserService {
    private final UserRepository repository;

    public UserServiceImpl(UserRepository repository) {
        this.repository = repository;
    }

    @Override
    public UserDto create(UserDto dto) {
        if (repository.existsByEmail(dto.getEmail())) {
            throw new ConflictException("Пользователь с таким email уже существует");
        }
        User user = new User(null, dto.getName(), dto.getEmail());
        return UserMapper.toUserDto(repository.save(user));
    }

    @Override
    public UserDto update(long id, UserDto dto) {
        User user = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        if (dto.getEmail() != null && repository.existsByEmailAndIdNot(dto.getEmail(), id)) {
            throw new ConflictException("Пользователь с таким email уже существует");
        }
        if (dto.getName() != null) {
            if (dto.getName().isBlank()) {
                throw new IllegalArgumentException("Имя не может быть пустым");
            }
            user.setName(dto.getName());
        }
        if (dto.getEmail() != null) {
            if (dto.getEmail().isBlank() || !dto.getEmail().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
                throw new IllegalArgumentException("Некорректный email");
            }
            user.setEmail(dto.getEmail());
        }
        return UserMapper.toUserDto(repository.save(user));
    }

    @Override
    public UserDto get(long id) {
        User user = repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Пользователь не найден"));
        return UserMapper.toUserDto(user);
    }

    @Override
    public List<UserDto> getAll() {
        return repository.findAll().stream().map(UserMapper::toUserDto).toList();
    }

    @Override
    public void delete(long id) {
        if (repository.findById(id).isEmpty()) {
            throw new NotFoundException("Пользователь не найден");
        }
        repository.deleteById(id);
    }
}
