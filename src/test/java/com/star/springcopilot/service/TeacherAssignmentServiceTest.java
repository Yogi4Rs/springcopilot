package com.star.springcopilot.service;

import com.star.springcopilot.dto.AssignmentReport;
import com.star.springcopilot.dto.ClassroomAssignments;
import com.star.springcopilot.entities.Classroom;
import com.star.springcopilot.entities.SubjectTeacher;
import com.star.springcopilot.entities.SubjectTeacherId;
import com.star.springcopilot.entities.Teacher;
import com.star.springcopilot.exception.InvalidAssignmentException;
import com.star.springcopilot.exception.NotFoundException;
import com.star.springcopilot.repository.ClassroomRepository;
import com.star.springcopilot.repository.SubjectTeacherRepository;
import com.star.springcopilot.repository.TeacherRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static com.star.springcopilot.service.TestData.classroom;
import static com.star.springcopilot.service.TestData.teacher;
import static com.star.springcopilot.service.TestData.teaches;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TeacherAssignmentServiceTest {

    @Mock ClassroomRepository classroomRepository;
    @Mock TeacherRepository teacherRepository;
    @Mock SubjectTeacherRepository subjectTeacherRepository;
    @InjectMocks TeacherAssignmentService service;

    // 9A: Maths Anita, Science David, English Priya; class teacher Priya
    Teacher anita = teacher(1, "Anita", "Sharma", "Mathematics");
    Teacher david = teacher(2, "David", "Miller", "Science");
    Teacher priya = teacher(3, "Priya", "Nair", "English");
    Teacher rajesh = teacher(4, "Rajesh", "Krishnan", "Mathematics");
    Teacher michael = teacher(9, "Michael", "Turner", "English");
    Classroom c9a;

    @BeforeEach
    void setUp() {
        c9a = classroom(1, "9A", 9, "A", priya);
    }

    private void given9aExists() {
        when(classroomRepository.findByName("9A")).thenReturn(Optional.of(c9a));
    }

    private void givenTeacher(Teacher t) {
        when(teacherRepository.findById(t.getId())).thenReturn(Optional.of(t));
    }

    @Nested
    class AssignClassTeacher {

        @Test
        void makesTeacherWhoTeachesTheClassItsClassTeacher() {
            given9aExists();
            givenTeacher(anita);
            when(subjectTeacherRepository.existsByClassroomIdAndTeacherId(1L, 1L)).thenReturn(true);
            when(classroomRepository.findByClassTeacherId(1L)).thenReturn(Optional.empty());
            when(subjectTeacherRepository.findByClassroomId(1L)).thenReturn(List.of(teaches(c9a, anita)));

            ClassroomAssignments result = service.assignClassTeacher("9A", 1L);

            assertThat(c9a.getClassTeacher()).isSameAs(anita);
            assertThat(result.classTeacher().name()).isEqualTo("Anita Sharma");
            verify(classroomRepository).flush();
        }

        @Test
        void rejectsTeacherWhoDoesNotTeachTheClass() {
            given9aExists();
            givenTeacher(rajesh);
            when(subjectTeacherRepository.existsByClassroomIdAndTeacherId(1L, 4L)).thenReturn(false);

            assertThatThrownBy(() -> service.assignClassTeacher("9A", 4L))
                    .isInstanceOf(InvalidAssignmentException.class)
                    .hasMessage("Rajesh Krishnan doesn't teach 9A; assign them as its Mathematics teacher first");
            assertThat(c9a.getClassTeacher()).isSameAs(priya);
        }

        @Test
        void rejectsTeacherWhoIsAlreadyClassTeacherOfAnotherClass() {
            Classroom c10b = classroom(4, "10B", 10, "B", anita);
            given9aExists();
            givenTeacher(anita);
            when(subjectTeacherRepository.existsByClassroomIdAndTeacherId(1L, 1L)).thenReturn(true);
            when(classroomRepository.findByClassTeacherId(1L)).thenReturn(Optional.of(c10b));

            assertThatThrownBy(() -> service.assignClassTeacher("9A", 1L))
                    .isInstanceOf(InvalidAssignmentException.class)
                    .hasMessageContaining("already the class teacher of 10B");
            verify(classroomRepository, never()).flush();
        }

        @Test
        void allowsReassigningTheCurrentClassTeacher() {
            given9aExists();
            givenTeacher(priya);
            when(subjectTeacherRepository.existsByClassroomIdAndTeacherId(1L, 3L)).thenReturn(true);
            when(classroomRepository.findByClassTeacherId(3L)).thenReturn(Optional.of(c9a));
            when(subjectTeacherRepository.findByClassroomId(1L)).thenReturn(List.of(teaches(c9a, priya)));

            assertThat(service.assignClassTeacher("9A", 3L).classTeacher().id()).isEqualTo(3L);
        }

        @Test
        void unknownClassIsNotFound() {
            when(classroomRepository.findByName("12Z")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.assignClassTeacher("12Z", 1L))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessage("Class '12Z' does not exist");
        }

        @Test
        void unknownTeacherIsNotFound() {
            given9aExists();
            when(teacherRepository.findById(999L)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> service.assignClassTeacher("9A", 999L))
                    .isInstanceOf(NotFoundException.class)
                    .hasMessage("Teacher 999 does not exist");
        }
    }

    @Nested
    class AssignSubjectTeacher {

        @Test
        void addsTeacherWhenTheSubjectHasNoTeacherYet() {
            given9aExists();
            givenTeacher(anita);
            when(subjectTeacherRepository.findById(new SubjectTeacherId(1L, "Mathematics"))).thenReturn(Optional.empty());
            when(subjectTeacherRepository.findByClassroomId(1L)).thenReturn(List.of(teaches(c9a, anita)));

            ClassroomAssignments result = service.assignSubjectTeacher("9A", 1L);

            ArgumentCaptor<SubjectTeacher> saved = ArgumentCaptor.forClass(SubjectTeacher.class);
            verify(subjectTeacherRepository).save(saved.capture());
            assertThat(saved.getValue().getId()).isEqualTo(new SubjectTeacherId(1L, "Mathematics"));
            assertThat(saved.getValue().getTeacher()).isSameAs(anita);
            assertThat(result.subjectTeachers().get("Mathematics").name()).isEqualTo("Anita Sharma");
            assertThat(result.subjectTeachers().get("Science")).isNull();
        }

        @Test
        void replacesTheCurrentTeacherOfThatSubject() {
            SubjectTeacher maths = teaches(c9a, anita);
            given9aExists();
            givenTeacher(rajesh);
            when(subjectTeacherRepository.findById(new SubjectTeacherId(1L, "Mathematics"))).thenReturn(Optional.of(maths));
            when(subjectTeacherRepository.findByClassroomId(1L)).thenReturn(List.of(maths));

            service.assignSubjectTeacher("9A", 4L);

            assertThat(maths.getTeacher()).isSameAs(rajesh);
            verify(subjectTeacherRepository, never()).save(any());
            verify(subjectTeacherRepository).flush();
        }

        @Test
        void assigningTheSameTeacherAgainChangesNothing() {
            SubjectTeacher maths = teaches(c9a, anita);
            given9aExists();
            givenTeacher(anita);
            when(subjectTeacherRepository.findById(new SubjectTeacherId(1L, "Mathematics"))).thenReturn(Optional.of(maths));
            when(subjectTeacherRepository.findByClassroomId(1L)).thenReturn(List.of(maths));

            service.assignSubjectTeacher("9A", 1L);

            verify(subjectTeacherRepository, never()).save(any());
            verify(subjectTeacherRepository, never()).flush();
        }

        @Test
        void refusesToReplaceTheClassTeacher() {
            SubjectTeacher english = teaches(c9a, priya);
            given9aExists();
            givenTeacher(michael);
            when(subjectTeacherRepository.findById(new SubjectTeacherId(1L, "English"))).thenReturn(Optional.of(english));

            assertThatThrownBy(() -> service.assignSubjectTeacher("9A", 9L))
                    .isInstanceOf(InvalidAssignmentException.class)
                    .hasMessage("Priya Nair is the class teacher of 9A; assign a different class teacher "
                            + "before replacing them as the English teacher");
            assertThat(english.getTeacher()).isSameAs(priya);
        }

        @Test
        void rejectsTeacherFromAnUntaughtDepartment() {
            Teacher historian = teacher(20, "Ravi", "Das", "History");
            given9aExists();
            givenTeacher(historian);

            assertThatThrownBy(() -> service.assignSubjectTeacher("9A", 20L))
                    .isInstanceOf(InvalidAssignmentException.class)
                    .hasMessageContaining("'History' is not a taught subject");
        }
    }

    @Nested
    class ValidateAssignments {

        @Test
        void validWhenEveryClassHasAllSubjectsAndAClassTeacherWhoTeachesIt() {
            when(classroomRepository.findAllWithClassTeacher()).thenReturn(List.of(c9a));
            when(subjectTeacherRepository.findAllWithClassroomAndTeacher())
                    .thenReturn(List.of(teaches(c9a, anita), teaches(c9a, david), teaches(c9a, priya)));

            AssignmentReport report = service.validateAssignments();

            assertThat(report.valid()).isTrue();
            assertThat(report.problems()).isEmpty();
        }

        @Test
        void reportsMissingSubjectAndMissingClassTeacher() {
            Classroom c9b = classroom(2, "9B", 9, "B");
            when(classroomRepository.findAllWithClassTeacher()).thenReturn(List.of(c9b));
            when(subjectTeacherRepository.findAllWithClassroomAndTeacher())
                    .thenReturn(List.of(teaches(c9b, rajesh), teaches(c9b, david)));

            assertThat(service.validateAssignments().problems())
                    .containsExactly("9B has no English teacher", "9B has no class teacher");
        }

        @Test
        void reportsTeacherOutsideTheirDepartmentAndClassTeacherWhoDoesNotTeachTheClass() {
            Classroom c10a = classroom(3, "10A", 10, "A", rajesh);
            when(classroomRepository.findAllWithClassTeacher()).thenReturn(List.of(c10a));
            when(subjectTeacherRepository.findAllWithClassroomAndTeacher()).thenReturn(List.of(
                    teaches(c10a, anita), teaches(c10a, "Science", priya), teaches(c10a, michael)));

            AssignmentReport report = service.validateAssignments();

            assertThat(report.valid()).isFalse();
            assertThat(report.problems()).containsExactly(
                    "10A: Priya Nair teaches Science but belongs to English",
                    "10A: class teacher Rajesh Krishnan doesn't teach the class");
        }
    }
}
