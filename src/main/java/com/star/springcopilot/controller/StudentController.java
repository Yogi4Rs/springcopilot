package com.star.springcopilot.controller;

import com.star.springcopilot.dto.NewStudent;
import com.star.springcopilot.dto.PageResponse;
import com.star.springcopilot.dto.StudentSummary;
import com.star.springcopilot.service.StudentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/students")
@RequiredArgsConstructor
public class StudentController {

    private final StudentService studentService;

    /** GET /api/students?page=0&size=10 (page is zero-based; size 1-50, default 10) */
    @GetMapping
    public PageResponse<StudentSummary> getStudents(@RequestParam(defaultValue = "0") int page,
                                                    @RequestParam(defaultValue = "" + StudentService.DEFAULT_PAGE_SIZE) int size) {
        return studentService.getStudents(page, size);
    }

    /** POST /api/students */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StudentSummary addStudent(@Valid @RequestBody NewStudent newStudent) {
        return studentService.addStudent(newStudent);
    }

    /** DELETE /api/students/5 */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeStudent(@PathVariable Long id) {
        studentService.removeStudent(id);
    }
}
