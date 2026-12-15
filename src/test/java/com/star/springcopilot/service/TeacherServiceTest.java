package com.star.springcopilot.service;

import com.star.springcopilot.dto.TeacherSummary;
import com.star.springcopilot.entities.Classroom;
import com.star.springcopilot.entities.Teacher;
import com.star.springcopilot.repository.ClassroomRepository;
import com.star.springcopilot.repository.SubjectTeacherRepository;
import com.star.springcopilot.repository.TeacherRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.util.List;

import static com.star.springcopilot.service.TestData.classroom;
import static com.star.springcopilot.service.TestData.teacher;
import static com.star.springcopilot.service.TestData.teaches;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TeacherServiceTest {

    @Mock TeacherRepository teacherRepository;
    @Mock SubjectTeacherRepository subjectTeacherRepository;
    @Mock ClassroomRepository classroomRepository;
    @InjectMocks TeacherService service;

    @Test
    void combinesSubjectClassesTaughtAndClassTeacherStatus() {
        Teacher anita = teacher(1, "Anita", "Sharma", "Mathematics");
        Teacher priya = teacher(3, "Priya", "Nair", "English");
        Teacher laura = teacher(5, "Laura", "Bennett", "Mathematics");
        Classroom c9a = classroom(1, "9A", 9, "A", priya);
        Classroom c10b = classroom(4, "10B", 10, "B");

        when(teacherRepository.findAll(Sort.by("department", "lastName", "firstName")))
                .thenReturn(List.of(priya, laura, anita));
        // returned out of order on purpose: 10B before 9A
        when(subjectTeacherRepository.findAllWithClassroomAndTeacher())
                .thenReturn(List.of(teaches(c10b, anita), teaches(c9a, anita), teaches(c9a, priya)));
        when(classroomRepository.findAllWithClassTeacher()).thenReturn(List.of(c9a, c10b));

        List<TeacherSummary> teachers = service.getAllTeachers();

        assertThat(teachers).containsExactly(
                new TeacherSummary(3L, "Priya", "Nair", "English", List.of("9A"), true, "9A"),
                new TeacherSummary(5L, "Laura", "Bennett", "Mathematics", List.of(), false, null),
                new TeacherSummary(1L, "Anita", "Sharma", "Mathematics", List.of("9A", "10B"), false, null));
    }
}
