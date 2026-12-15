package com.star.springcopilot.controller;

import com.star.springcopilot.dto.NewTeacher;
import com.star.springcopilot.dto.TeacherSummary;
import com.star.springcopilot.service.TeacherService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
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

    /** POST /api/teachers */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TeacherSummary addTeacher(@Valid @RequestBody NewTeacher newTeacher) {
        return teacherService.addTeacher(newTeacher);
    }

    /** DELETE /api/teachers/5 */
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeTeacher(@PathVariable Long id) {
        teacherService.removeTeacher(id);
    }
}
