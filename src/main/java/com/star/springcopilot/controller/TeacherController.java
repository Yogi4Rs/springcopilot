package com.star.springcopilot.controller;

import com.star.springcopilot.dto.TeacherSummary;
import com.star.springcopilot.service.TeacherService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/teachers")
@RequiredArgsConstructor
public class TeacherController {

    private final TeacherService teacherService;

    /** GET /api/teachers */
    @GetMapping
    public List<TeacherSummary> getAllTeachers() {
        return teacherService.getAllTeachers();
    }
}
