package com.campusconnect.service;

import com.campusconnect.model.Course;
import com.campusconnect.repository.CourseRepository;
import com.campusconnect.repository.EnrollmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class CourseService {
    private final CourseRepository repository;
    private final EnrollmentRepository enrollmentRepository;

    public CourseService(CourseRepository repository, EnrollmentRepository enrollmentRepository) {
        this.repository = repository;
        this.enrollmentRepository = enrollmentRepository;
    }

    @Transactional(readOnly = true)
    public List<Course> findAll() { return repository.findAll(); }

    @Transactional(readOnly = true)
    public Course findById(Long id) {
        return repository.findById(id).orElseThrow(() -> new IllegalArgumentException("Course not found"));
    }

    @Transactional(readOnly = true)
    public boolean codeExists(String code, Long id) {
        if (code == null || code.isBlank()) {
            return false;
        }
        String normalizedCode = normalizeCode(code);
        return id == null
                ? repository.existsByCodeIgnoreCase(normalizedCode)
                : repository.existsByCodeIgnoreCaseAndIdNot(normalizedCode, id);
    }

    public Course save(Course course) {
        if (course == null) {
            throw new IllegalArgumentException("Course cannot be null");
        }
        if (course.getCode() != null) {
            course.setCode(normalizeCode(course.getCode()));
        }
        if (course.getTitle() != null) {
            course.setTitle(course.getTitle().trim());
        }
        if (course.getDepartment() != null) {
            course.setDepartment(course.getDepartment().trim());
        }
        return repository.save(course);
    }

    public void delete(Long id) {
        if (!repository.existsById(id)) {
            throw new IllegalArgumentException("Course not found.");
        }
        if (enrollmentRepository.existsByCourseId(id)) {
            throw new IllegalStateException("Cannot delete this course while enrollments exist.");
        }
        repository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public long count() { return repository.count(); }

    private String normalizeCode(String code) {
        return code == null ? null : code.trim().toUpperCase(Locale.ROOT);
    }
}
