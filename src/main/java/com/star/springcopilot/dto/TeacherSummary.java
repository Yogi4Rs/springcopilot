package com.star.springcopilot.dto;

import java.util.List;

/**
 * A teacher with the subject they teach, the classes they teach it to, and whether they are
 * the class (homeroom) teacher of a class.
 *
 * @param classTeacherOf name of the class they are in charge of, or null when {@code classTeacher} is false
 */
public record TeacherSummary(Long id,
                             String firstName,
                             String lastName,
                             String subject,
                             List<String> classesTaught,
                             boolean classTeacher,
                             String classTeacherOf) {
}
