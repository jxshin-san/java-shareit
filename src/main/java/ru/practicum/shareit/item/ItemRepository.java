package ru.practicum.shareit.item;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.practicum.shareit.item.model.Item;

public interface ItemRepository extends JpaRepository<Item, Long> {
    List<Item> findAllByOwner_IdOrderById(long ownerId);

    List<Item> findAllByRequest_IdOrderById(long requestId);

    default List<Item> findAllByOwnerId(long ownerId) {
        return findAllByOwner_IdOrderById(ownerId);
    }

    default List<Item> findAllByRequestId(long requestId) {
        return findAllByRequest_IdOrderById(requestId);
    }

    @Query("select i from Item i where i.available = true and " +
           "(upper(i.name) like upper(concat('%', :text, '%')) or " +
           "upper(i.description) like upper(concat('%', :text, '%'))) order by i.id")
    List<Item> search(@Param("text") String text);
}
