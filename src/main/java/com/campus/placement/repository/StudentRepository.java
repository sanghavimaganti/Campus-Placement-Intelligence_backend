package com.campus.placement.repository;

import com.campus.placement.entity.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {

    Optional<Student> findByRollNumberIgnoreCase(String rollNumber);

    Optional<Student> findByEmailIgnoreCase(String email);

    @Query("SELECT s FROM Student s WHERE LOWER(s.rollNumber) = LOWER(:identifier) OR LOWER(s.email) = LOWER(:identifier)")
    Optional<Student> findByRollNumberOrEmailIgnoreCase(@Param("identifier") String identifier);

    List<Student> findAllByOrderByCgpaDesc();
}
