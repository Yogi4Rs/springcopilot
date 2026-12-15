package com.star.springcopilot.controller;

import com.star.springcopilot.dto.AssignmentReport;
import com.star.springcopilot.dto.ClassroomAssignments;
import com.star.springcopilot.dto.StudentSummary;
import com.star.springcopilot.service.StudentService;
import com.star.springcopilot.service.TeacherAssignmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/classrooms")
@RequiredArgsConstructor
public class ClassroomController {

    private final StudentService studentService;
    private final TeacherAssignmentService assignmentService;

    /** GET /api/classrooms/9A/students */
    @GetMapping("/{className}/students")
    public List<StudentSummary> getStudentsInClass(@PathVariable String className) {
        return studentService.getStudentsInClass(className);
    }

    /** GET /api/classrooms/9A/teachers: class teacher plus the Maths, Science and English teachers */
    @GetMapping("/{className}/teachers")
    public ClassroomAssignments getTeachers(@PathVariable String className) {
        return assignmentService.getAssignments(className);
    }

    /** PUT /api/classrooms/9A/subject-teachers/5: teacher 5 now teaches their subject to 9A */
    @PutMapping("/{className}/subject-teachers/{teacherId}")
    public ClassroomAssignments assignSubjectTeacher(@PathVariable String className, @PathVariable Long teacherId) {
        return assignmentService.assignSubjectTeacher(className, teacherId);
    }

    /** PUT /api/classrooms/9A/class-teacher/1: teacher 1 becomes 9A's class (homeroom) teacher */
    @PutMapping("/{className}/class-teacher/{teacherId}")
    public ClassroomAssignments assignClassTeacher(@PathVariable String className, @PathVariable Long teacherId) {
        return assignmentService.assignClassTeacher(className, teacherId);
    }

    /** GET /api/classrooms/validation: checks every class's teacher assignments */
    @GetMapping("/validation")
    public AssignmentReport validateAssignments() {
        return assignmentService.validateAssignments();
    }
}
