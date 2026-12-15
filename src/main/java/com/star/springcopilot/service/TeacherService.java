package com.star.springcopilot.service;

import com.star.springcopilot.dto.AddressDto;
import com.star.springcopilot.dto.NewTeacher;
import com.star.springcopilot.dto.TeacherSummary;
import com.star.springcopilot.entities.Classroom;
import com.star.springcopilot.entities.Departments;
import com.star.springcopilot.entities.SubjectTeacher;
import com.star.springcopilot.entities.Teacher;
import com.star.springcopilot.exception.InvalidAssignmentException;
import com.star.springcopilot.exception.NotFoundException;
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

    private static final Comparator<SubjectTeacher> BY_CLASS =
            Comparator.comparing((SubjectTeacher st) -> st.getClassroom().getGrade())
                    .thenComparing(st -> st.getClassroom().getSection());

    private final TeacherRepository teacherRepository;
    private final SubjectTeacherRepository subjectTeacherRepository;
    private final ClassroomRepository classroomRepository;

    /** Every teacher with their subject, the classes they teach it to, and whether they are a class teacher. */
    public List<TeacherSummary> getAllTeachers() {
        // Three queries in total, whatever the number of teachers.
        Map<Long, List<String>> classesByTeacher = subjectTeacherRepository.findAllWithClassroomAndTeacher().stream()
                .sorted(BY_CLASS)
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

    /** Adds a teacher. They teach no class until they are assigned to one. */
    @Transactional
    public TeacherSummary addTeacher(NewTeacher newTeacher) {
        if (!Departments.ALL.contains(newTeacher.subject())) {
            throw new IllegalArgumentException("subject must be one of " + String.join(", ", Departments.ALL));
        }
        Teacher teacher = teacherRepository.saveAndFlush(new Teacher(null, newTeacher.firstName(), newTeacher.lastName(),
                newTeacher.subject(), AddressDto.toEntity(newTeacher.address())));
        return new TeacherSummary(teacher.getId(), teacher.getFirstName(), teacher.getLastName(), teacher.getDepartment(),
                List.of(), false, null);
    }

    /**
     * Removes a teacher and their address. Refused while they teach a class, which would lose its teacher for
     * that subject. A class teacher always teaches their class, so this covers them too.
     */
    @Transactional
    public void removeTeacher(Long id) {
        Teacher teacher = teacherRepository.findById(id).orElseThrow(() -> NotFoundException.teacher(id));
        List<SubjectTeacher> assignments = subjectTeacherRepository.findByTeacherId(id);
        if (!assignments.isEmpty()) {
            String classes = assignments.stream().sorted(BY_CLASS).map(st -> st.getClassroom().getName())
                    .collect(Collectors.joining(", "));
            throw new InvalidAssignmentException(teacher.getFirstName() + " " + teacher.getLastName() + " still teaches "
                    + classes + "; assign another " + teacher.getDepartment() + " teacher there first");
        }
        teacherRepository.delete(teacher);
        teacherRepository.flush();
    }
}
