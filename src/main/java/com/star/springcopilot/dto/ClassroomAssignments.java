package com.star.springcopilot.dto;

import java.util.Map;

/**
 * Who teaches a class: its class (homeroom) teacher and one teacher per subject.
 *
 * @param subjectTeachers subject name to teacher, in Maths, Science, English order; a missing subject maps to null
 */
public record ClassroomAssignments(String className, TeacherRef classTeacher, Map<String, TeacherRef> subjectTeachers) {
}
