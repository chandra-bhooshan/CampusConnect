package com.campusconnect.controller;

import com.campusconnect.model.Course;
import com.campusconnect.model.Student;
import com.campusconnect.service.CourseService;
import com.campusconnect.service.EnrollmentService;
import com.campusconnect.service.StudentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class CampusController {
    private final StudentService studentService;
    private final CourseService courseService;
    private final EnrollmentService enrollmentService;

    public CampusController(StudentService studentService, CourseService courseService,
                            EnrollmentService enrollmentService) {
        this.studentService = studentService;
        this.courseService = courseService;
        this.enrollmentService = enrollmentService;
    }

    @ModelAttribute("activePage")
    public String activePage(HttpServletRequest request) {
        if (request == null) return "";
        String path = request.getServletPath();
        if (path == null) return "";
        if ("/".equals(path)) return "dashboard";
        if (path.startsWith("/students")) return "students";
        if (path.startsWith("/courses")) return "courses";
        if (path.startsWith("/enrollments")) return "enrollments";
        if (path.startsWith("/verify")) return "verify";
        if (path.startsWith("/copilot")) return "copilot";
        return "";
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        model.addAttribute("studentCount", studentService.count());
        model.addAttribute("courseCount", courseService.count());
        model.addAttribute("enrollmentCount", enrollmentService.count());
        model.addAttribute("recentStudents", studentService.findRecent());
        return "dashboard";
    }

    @GetMapping("/students")
    public String students(Model model) {
        model.addAttribute("students", studentService.findAll());
        return "students";
    }

    @GetMapping("/students/new")
    public String newStudent(Model model) {
        model.addAttribute("student", new Student());
        model.addAttribute("pageTitle", "Add student");
        return "student-form";
    }

    @PostMapping("/students/save")
    public String saveStudent(@Valid @ModelAttribute("student") Student student, BindingResult result,
                              Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("pageTitle", student.getId() == null ? "Add student" : "Edit student");
            return "student-form";
        }
        if (studentService.emailExists(student.getEmail(), student.getId())) {
            result.rejectValue("email", "duplicate", "A student with this email already exists.");
            model.addAttribute("pageTitle", student.getId() == null ? "Add student" : "Edit student");
            return "student-form";
        }
        studentService.save(student);
        redirect.addFlashAttribute("success", "Student record saved successfully.");
        return "redirect:/students";
    }

    @GetMapping("/students/edit/{id}")
    public String editStudent(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        try {
            model.addAttribute("student", studentService.findById(id));
            model.addAttribute("pageTitle", "Edit student");
            return "student-form";
        } catch (Exception ex) {
            redirect.addFlashAttribute("error", "Student record not found.");
            return "redirect:/students";
        }
    }

    @PostMapping("/students/delete/{id}")
    public String deleteStudent(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            studentService.delete(id);
            redirect.addFlashAttribute("success", "Student deleted.");
        } catch (Exception ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/students";
    }

    @GetMapping("/courses")
    public String courses(Model model) {
        model.addAttribute("courses", courseService.findAll());
        return "courses";
    }

    @GetMapping("/courses/new")
    public String newCourse(Model model) {
        model.addAttribute("course", new Course());
        model.addAttribute("pageTitle", "Add course");
        return "course-form";
    }

    @PostMapping("/courses/save")
    public String saveCourse(@Valid @ModelAttribute("course") Course course, BindingResult result,
                             Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("pageTitle", course.getId() == null ? "Add course" : "Edit course");
            return "course-form";
        }
        if (courseService.codeExists(course.getCode(), course.getId())) {
            result.rejectValue("code", "duplicate", "A course with this code already exists.");
            model.addAttribute("pageTitle", course.getId() == null ? "Add course" : "Edit course");
            return "course-form";
        }
        courseService.save(course);
        redirect.addFlashAttribute("success", "Course saved successfully.");
        return "redirect:/courses";
    }

    @GetMapping("/courses/edit/{id}")
    public String editCourse(@PathVariable Long id, Model model, RedirectAttributes redirect) {
        try {
            model.addAttribute("course", courseService.findById(id));
            model.addAttribute("pageTitle", "Edit course");
            return "course-form";
        } catch (Exception ex) {
            redirect.addFlashAttribute("error", "Course record not found.");
            return "redirect:/courses";
        }
    }

    @PostMapping("/courses/delete/{id}")
    public String deleteCourse(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            courseService.delete(id);
            redirect.addFlashAttribute("success", "Course deleted.");
        } catch (Exception ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/courses";
    }

    @GetMapping("/enrollments")
    public String enrollments(Model model) {
        model.addAttribute("enrollments", enrollmentService.findAll());
        model.addAttribute("students", studentService.findAll());
        model.addAttribute("courses", courseService.findAll());
        return "enrollments";
    }

    @PostMapping("/enrollments/save")
    public String saveEnrollment(@RequestParam(required = false) Long studentId,
                                 @RequestParam(required = false) Long courseId,
                                 RedirectAttributes redirect) {
        if (studentId == null || courseId == null) {
            redirect.addFlashAttribute("error", "Please select both a student and a course.");
            return "redirect:/enrollments";
        }
        try {
            enrollmentService.enroll(studentId, courseId);
            redirect.addFlashAttribute("success", "Student enrolled successfully.");
        } catch (Exception ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/enrollments";
    }

    @PostMapping("/enrollments/delete/{id}")
    public String deleteEnrollment(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            enrollmentService.delete(id);
            redirect.addFlashAttribute("success", "Enrollment removed.");
        } catch (Exception ex) {
            redirect.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/enrollments";
    }
}
