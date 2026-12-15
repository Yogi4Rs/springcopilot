package com.star.springcopilot.service;

import com.star.springcopilot.dto.PageResponse;
import com.star.springcopilot.dto.StudentSummary;
import com.star.springcopilot.entities.Classroom;
import com.star.springcopilot.exception.NotFoundException;
import com.star.springcopilot.repository.ClassroomRepository;
import com.star.springcopilot.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class StudentService {

    public static final int DEFAULT_PAGE_SIZE = 10;
    public static final int MAX_PAGE_SIZE = 50;

    private final StudentRepository studentRepository;
    private final ClassroomRepository classroomRepository;

    /**
     * One page of students, ordered by id.
     *
     * @param page zero-based page number
     * @param size students per page, 1 to {@value #MAX_PAGE_SIZE}
     */
    public PageResponse<StudentSummary> getStudents(int page, int size) {
        if (page < 0) {
            throw new IllegalArgumentException("page must be 0 or more");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("size must be between 1 and " + MAX_PAGE_SIZE);
        }
        return PageResponse.of(studentRepository.findAll(PageRequest.of(page, size, Sort.by("id")))
                .map(StudentSummary::from));
    }

    /** Every student in a class, by last name then first name. */
    public List<StudentSummary> getStudentsInClass(String className) {
        Classroom classroom = classroomRepository.findByName(className)
                .orElseThrow(() -> NotFoundException.classroom(className));
        return studentRepository.findByClassroomIdOrderByLastNameAscFirstNameAsc(classroom.getId()).stream()
                .map(StudentSummary::from)
                .toList();
    }
}
