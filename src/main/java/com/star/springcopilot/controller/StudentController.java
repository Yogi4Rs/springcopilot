package com.star.springcopilot.controller;

import com.star.springcopilot.dto.PageResponse;
import com.star.springcopilot.dto.StudentSummary;
import com.star.springcopilot.service.StudentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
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
}
