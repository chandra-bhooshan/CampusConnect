package com.campusconnect.repository;

import com.campusconnect.model.Course;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CourseRepository extends JpaRepository<Course, Long> {
    boolean existsByCodeIgnoreCase(String code);
    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);
    Optional<Course> findByCodeIgnoreCase(String code);
    List<Course> findByDepartmentIgnoreCase(String department);
    List<Course> findByTitleContainingIgnoreCase(String title);
}
