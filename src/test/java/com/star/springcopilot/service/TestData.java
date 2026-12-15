package com.star.springcopilot.service;

import com.star.springcopilot.entities.Address;
import com.star.springcopilot.entities.Classroom;
import com.star.springcopilot.entities.Student;
import com.star.springcopilot.entities.SubjectTeacher;
import com.star.springcopilot.entities.SubjectTeacherId;
import com.star.springcopilot.entities.Teacher;

/** Small builders for in-memory entities used by the Mockito unit tests. */
final class TestData {

    private TestData() {
    }

    static Teacher teacher(long id, String firstName, String lastName, String department) {
        return new Teacher(id, firstName, lastName, department, null);
    }

    static Classroom classroom(long id, String name, int grade, String section) {
        Classroom classroom = new Classroom(name, (short) grade, section, "R-" + id);
        classroom.setId(id);
        return classroom;
    }

    static Classroom classroom(long id, String name, int grade, String section, Teacher classTeacher) {
        Classroom classroom = classroom(id, name, grade, section);
        classroom.setClassTeacher(classTeacher);
        return classroom;
    }

    /** Assignment for the teacher's own department. */
    static SubjectTeacher teaches(Classroom classroom, Teacher teacher) {
        return new SubjectTeacher(classroom, teacher);
    }

    /** Assignment recorded under {@code subject}, whatever the teacher's department (to model bad data). */
    static SubjectTeacher teaches(Classroom classroom, String subject, Teacher teacher) {
        SubjectTeacher st = new SubjectTeacher(classroom, teacher);
        st.setId(new SubjectTeacherId(classroom.getId(), subject));
        return st;
    }

    static Student student(long id, String firstName, String lastName, Classroom classroom) {
        return new Student(id, firstName, lastName, classroom, new Address(id, "1", "MG Road", "Bengaluru"));
    }
}
