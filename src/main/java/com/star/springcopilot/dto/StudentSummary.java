package com.star.springcopilot.dto;

import com.star.springcopilot.entities.Student;

public record StudentSummary(Long id, String firstName, String lastName, String className, AddressDto address) {

    public static StudentSummary from(Student student) {
        return new StudentSummary(student.getId(), student.getFirstName(), student.getLastName(),
                student.getClassroom().getName(), AddressDto.from(student.getAddress()));
    }
}
