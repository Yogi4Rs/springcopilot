package com.star.springcopilot.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "classroom")
@Getter
@Setter
@ToString
@NoArgsConstructor
public class Classroom {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false, unique = true, length = 10)
    private String name;

    @Column(name = "grade", nullable = false)
    private Short grade;

    @Column(name = "section", nullable = false, length = 5)
    private String section;

    @Column(name = "room_number", length = 10)
    private String roomNumber;

    /**
     * The homeroom teacher in charge of this class. Must be one of this class's subject teachers,
     * and a teacher can be class teacher of at most one class (both enforced by the database).
     */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "class_teacher_id", unique = true)
    @ToString.Exclude
    private Teacher classTeacher;

    @OneToMany(mappedBy = "classroom")
    @ToString.Exclude
    private List<Student> students = new ArrayList<>();

    /** One entry per department: the Maths, Science and English teacher of this class. */
    @OneToMany(mappedBy = "classroom")
    @ToString.Exclude
    private List<SubjectTeacher> subjectTeachers = new ArrayList<>();

    public Classroom(String name, Short grade, String section, String roomNumber) {
        this.name = name;
        this.grade = grade;
        this.section = section;
        this.roomNumber = roomNumber;
    }
}
