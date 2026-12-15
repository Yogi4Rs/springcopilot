package com.star.springcopilot.repository;

import com.star.springcopilot.TestcontainersConfiguration;
import com.star.springcopilot.entities.Classroom;
import com.star.springcopilot.entities.SubjectTeacher;
import com.star.springcopilot.entities.SubjectTeacherId;
import com.star.springcopilot.entities.Teacher;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The database is the last line of defence: these write through the repositories, bypassing the
 * service checks, and expect PostgreSQL's constraints to reject the bad data.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class DatabaseConstraintsTest {

    @Autowired ClassroomRepository classrooms;
    @Autowired TeacherRepository teachers;
    @Autowired SubjectTeacherRepository subjectTeachers;

    private Classroom classroom(String name) {
        return classrooms.findByName(name).orElseThrow();
    }

    private Teacher teacher(long id) {
        return teachers.findById(id).orElseThrow();
    }

    @Test
    void seedDataLoaded() {
        assertThat(classrooms.count()).isEqualTo(4);
        assertThat(teachers.count()).isEqualTo(9);
        assertThat(subjectTeachers.count()).isEqualTo(12);
        assertThat(classroom("9A").getClassTeacher().getFirstName()).isEqualTo("Priya");
    }

    @Test
    void classTeacherMustTeachTheClass() {
        Classroom c9a = classroom("9A");
        c9a.setClassTeacher(teacher(5));  // Laura teaches only 10A

        assertThatThrownBy(classrooms::flush).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void teacherCannotBeClassTeacherOfTwoClasses() {
        Classroom c9b = classroom("9B");
        c9b.setClassTeacher(teacher(8));  // Kavitha teaches 9B, but is already class teacher of 10B

        assertThatThrownBy(classrooms::flush).isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void subjectTeacherMustBelongToThatDepartment() {
        Classroom c9a = classroom("9A");
        subjectTeachers.deleteById(new SubjectTeacherId(c9a.getId(), "Mathematics"));
        subjectTeachers.flush();

        SubjectTeacher wrong = new SubjectTeacher(c9a, teacher(2));  // David is a Science teacher...
        wrong.setId(new SubjectTeacherId(c9a.getId(), "Mathematics"));  // ...recorded as 9A's Maths teacher
        subjectTeachers.save(wrong);

        assertThatThrownBy(subjectTeachers::flush).isInstanceOf(DataIntegrityViolationException.class);
    }
}
