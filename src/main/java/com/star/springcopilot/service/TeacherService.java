package com.star.springcopilot.service;

import com.star.springcopilot.dto.TeacherSummary;
import com.star.springcopilot.entities.Classroom;
import com.star.springcopilot.entities.SubjectTeacher;
import com.star.springcopilot.repository.ClassroomRepository;
import com.star.springcopilot.repository.SubjectTeacherRepository;
import com.star.springcopilot.repository.TeacherRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TeacherService {

    private final TeacherRepository teacherRepository;
    private final SubjectTeacherRepository subjectTeacherRepository;
    private final ClassroomRepository classroomRepository;

    /** Every teacher with their subject, the classes they teach it to, and whether they are a class teacher. */
    public List<TeacherSummary> getAllTeachers() {
        // Three queries in total, whatever the number of teachers.
        Map<Long, List<String>> classesByTeacher = subjectTeacherRepository.findAllWithClassroomAndTeacher().stream()
                .sorted(Comparator.comparing((SubjectTeacher st) -> st.getClassroom().getGrade())
                        .thenComparing(st -> st.getClassroom().getSection()))
                .collect(Collectors.groupingBy(st -> st.getTeacher().getId(),
                        Collectors.mapping(st -> st.getClassroom().getName(), Collectors.toList())));

        Map<Long, String> classTeacherOf = classroomRepository.findAllWithClassTeacher().stream()
                .filter(c -> c.getClassTeacher() != null)
                .collect(Collectors.toMap(c -> c.getClassTeacher().getId(), Classroom::getName));

        return teacherRepository.findAll(Sort.by("department", "lastName", "firstName")).stream()
                .map(t -> new TeacherSummary(
                        t.getId(),
                        t.getFirstName(),
                        t.getLastName(),
                        t.getDepartment(),
                        classesByTeacher.getOrDefault(t.getId(), List.of()),
                        classTeacherOf.containsKey(t.getId()),
                        classTeacherOf.get(t.getId())))
                .toList();
    }
}
