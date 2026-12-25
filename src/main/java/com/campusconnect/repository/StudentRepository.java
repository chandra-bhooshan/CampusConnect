package com.campusconnect.repository;

import com.campusconnect.model.Student;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface StudentRepository extends JpaRepository<Student, Long> {
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);
    List<Student> findTop5ByOrderByIdDesc();
    List<Student> findByNameContainingIgnoreCase(String name);
    List<Student> findByDepartmentIgnoreCase(String department);
    Optional<Student> findByEmailIgnoreCase(String email);
}
