package com.star.springcopilot.dto;

import com.star.springcopilot.entities.Teacher;

public record TeacherRef(Long id, String name) {

    public static TeacherRef from(Teacher teacher) {
        return teacher == null ? null : new TeacherRef(teacher.getId(), teacher.getFirstName() + " " + teacher.getLastName());
    }
}
