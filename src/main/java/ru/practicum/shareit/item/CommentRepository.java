package ru.practicum.shareit.item;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CommentRepository extends JpaRepository<Comment, Long> {
    @EntityGraph(attributePaths = "author")
    List<Comment> findAllByItem_IdOrderByCreatedDesc(long itemId);

    @EntityGraph(attributePaths = "author")
    List<Comment> findAllByItem_IdInOrderByCreatedDesc(List<Long> itemIds);
}
