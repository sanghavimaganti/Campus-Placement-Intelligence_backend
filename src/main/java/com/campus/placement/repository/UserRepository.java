package com.campus.placement.repository;

import com.campus.placement.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmailIgnoreCase(String email);

    Optional<User> findByStudentId(Long studentId);

    @Query("SELECT u FROM User u WHERE u.role = :role AND (LOWER(u.email) = LOWER(:identifier) OR LOWER(u.name) = LOWER(:identifier))")
    Optional<User> findByRoleAndIdentifier(@Param("role") String role, @Param("identifier") String identifier);

    @Query("SELECT u FROM User u WHERE u.studentId = :studentId OR LOWER(u.email) = LOWER(:email)")
    Optional<User> findByStudentIdOrEmailIgnoreCase(@Param("studentId") Long studentId, @Param("email") String email);
}
