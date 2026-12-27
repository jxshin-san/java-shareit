package ru.practicum.shareit.request;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ItemRequestRepository extends JpaRepository<ItemRequest, Long> {
    List<ItemRequest> findAllByOrderByCreatedDesc();

    List<ItemRequest> findAllByRequestor_IdOrderByCreatedDesc(long requestorId);

    List<ItemRequest> findAllByRequestor_IdNotOrderByCreatedDesc(long requestorId, Pageable pageable);

    default List<ItemRequest> all() {
        return findAll();
    }
}
