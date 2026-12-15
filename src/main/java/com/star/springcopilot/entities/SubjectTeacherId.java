package com.star.springcopilot.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.io.Serializable;

/** Primary key of subject_teacher: one teacher per (classroom, department). */
@Embeddable
@Getter
@Setter
@ToString
@EqualsAndHashCode
@NoArgsConstructor
@AllArgsConstructor
public class SubjectTeacherId implements Serializable {

    @Column(name = "classroom_id")
    private Long classroomId;

    @Column(name = "department", length = 100)
    private String department;
}
