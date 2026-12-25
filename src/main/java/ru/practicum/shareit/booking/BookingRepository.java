package ru.practicum.shareit.booking;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByBooker_Id(long bookerId, Sort sort);

    List<Booking> findByItem_Owner_Id(long ownerId, Sort sort);

    List<Booking> findByItem_IdAndStatusAndStartAfter(
            long itemId, BookingStatus status, LocalDateTime now, Sort sort);

    List<Booking> findByItem_IdAndStatusAndStartBeforeAndEndAfter(
            long itemId, BookingStatus status, LocalDateTime start, LocalDateTime end, Sort sort);

    List<Booking> findByItem_Id(long itemId);

    @Query("select b from Booking b join fetch b.booker " +
            "where b.item.id in :itemIds and b.status = :status " +
            "and (b.end < :now or b.start > :now)")
    List<Booking> findRelevantForItems(@Param("itemIds") List<Long> itemIds,
                                       @Param("status") BookingStatus status,
                                       @Param("now") LocalDateTime now);

    boolean existsByBooker_IdAndItem_IdAndStatusAndEndBefore(
            Long bookerId, Long itemId, BookingStatus status, LocalDateTime end);

    @Query("select b from Booking b " +
            "join fetch b.item i left join fetch i.request join fetch b.booker " +
            "where ((:owner = true and i.owner.id = :userId) " +
            "or (:owner = false and b.booker.id = :userId)) " +
            "and (:state = 'ALL' " +
            "or (:state = 'CURRENT' and b.start <= :now and b.end >= :now) " +
            "or (:state = 'PAST' and b.end < :now) " +
            "or (:state = 'FUTURE' and b.start > :now) " +
            "or (:state = 'WAITING' and b.status = ru.practicum.shareit.booking.BookingStatus.WAITING) " +
            "or (:state = 'REJECTED' and b.status = ru.practicum.shareit.booking.BookingStatus.REJECTED)) " +
            "order by b.start desc")
    List<Booking> findForUserByState(@Param("userId") long userId,
                                     @Param("owner") boolean owner,
                                     @Param("state") String state,
                                     @Param("now") LocalDateTime now);

    @Override
    @EntityGraph(attributePaths = {"item", "item.request", "booker"})
    Optional<Booking> findById(Long id);

    default Optional<Booking> find(long id) {
        return findById(id);
    }

    default List<Booking> all() {
        return findAll();
    }
}
