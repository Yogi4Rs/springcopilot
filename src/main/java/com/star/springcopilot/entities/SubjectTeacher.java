package com.star.springcopilot.entities;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * The teacher who teaches one subject (department) to one classroom.
 * The database also checks, via a composite foreign key on (teacher_id, department),
 * that the teacher belongs to that department.
 */
@Entity
@Table(name = "subject_teacher")
@Getter
@Setter
@ToString
@NoArgsConstructor
public class SubjectTeacher {

    @EmbeddedId
    private SubjectTeacherId id;

    @MapsId("classroomId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "classroom_id")
    @ToString.Exclude
    private Classroom classroom;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "teacher_id", nullable = false)
    @ToString.Exclude
    private Teacher teacher;

    public SubjectTeacher(Classroom classroom, Teacher teacher) {
        this.id = new SubjectTeacherId(classroom.getId(), teacher.getDepartment());
        this.classroom = classroom;
        this.teacher = teacher;
    }

    public String getDepartment() {
        return id.getDepartment();
    }
}
