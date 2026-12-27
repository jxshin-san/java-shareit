package ru.practicum.shareit.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {
    @Query("select case when count(u) > 0 then true else false end from User u where upper(u.email) = upper(:email)")
    boolean existsByEmail(@Param("email") String email);

    @Query("select case when count(u) > 0 then true else false end from User u "
            + "where upper(u.email) = upper(:email) and u.id <> :id")
    boolean existsByEmailAndIdNot(@Param("email") String email, @Param("id") long id);
}
