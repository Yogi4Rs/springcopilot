package com.star.springcopilot.service;

import com.star.springcopilot.dto.AssignmentReport;
import com.star.springcopilot.dto.ClassroomAssignments;
import com.star.springcopilot.dto.TeacherRef;
import com.star.springcopilot.entities.Classroom;
import com.star.springcopilot.entities.Departments;
import com.star.springcopilot.entities.SubjectTeacher;
import com.star.springcopilot.entities.SubjectTeacherId;
import com.star.springcopilot.entities.Teacher;
import com.star.springcopilot.exception.InvalidAssignmentException;
import com.star.springcopilot.exception.NotFoundException;
import com.star.springcopilot.repository.ClassroomRepository;
import com.star.springcopilot.repository.SubjectTeacherRepository;
import com.star.springcopilot.repository.TeacherRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Assigns subject teachers and class (homeroom) teachers to classes, enforcing the rules:
 * <ul>
 *   <li>a class has at most one teacher per subject, and the teacher must belong to that subject's department;</li>
 *   <li>the class teacher must teach that class;</li>
 *   <li>a teacher is class teacher of at most one class.</li>
 * </ul>
 * The database enforces the same rules; checking here first gives clear error messages.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TeacherAssignmentService {

    private final ClassroomRepository classroomRepository;
    private final TeacherRepository teacherRepository;
    private final SubjectTeacherRepository subjectTeacherRepository;

    public ClassroomAssignments getAssignments(String className) {
        return toAssignments(findClassroom(className));
    }

    /**
     * Makes the teacher the class's teacher for their own subject, replacing whoever taught it before.
     * The current class teacher can't be replaced this way: choose a new class teacher first.
     */
    @Transactional
    public ClassroomAssignments assignSubjectTeacher(String className, Long teacherId) {
        Classroom classroom = findClassroom(className);
        Teacher teacher = findTeacher(teacherId);
        String subject = teacher.getDepartment();
        if (!Departments.ALL.contains(subject)) {
            throw new InvalidAssignmentException(name(teacher) + "'s department '" + subject + "' is not a taught subject");
        }

        Optional<SubjectTeacher> existing = subjectTeacherRepository.findById(new SubjectTeacherId(classroom.getId(), subject));
        if (existing.isPresent()) {
            Teacher current = existing.get().getTeacher();
            if (current.getId().equals(teacher.getId())) {
                return toAssignments(classroom);  // already assigned: nothing to do
            }
            if (isClassTeacher(classroom, current)) {
                throw new InvalidAssignmentException(name(current) + " is the class teacher of " + classroom.getName()
                        + "; assign a different class teacher before replacing them as the " + subject + " teacher");
            }
            existing.get().setTeacher(teacher);
        } else {
            subjectTeacherRepository.save(new SubjectTeacher(classroom, teacher));
        }
        subjectTeacherRepository.flush();
        return toAssignments(classroom);
    }

    /** Makes the teacher the class (homeroom) teacher of the class. */
    @Transactional
    public ClassroomAssignments assignClassTeacher(String className, Long teacherId) {
        Classroom classroom = findClassroom(className);
        Teacher teacher = findTeacher(teacherId);

        if (!subjectTeacherRepository.existsByClassroomIdAndTeacherId(classroom.getId(), teacher.getId())) {
            throw new InvalidAssignmentException(name(teacher) + " doesn't teach " + classroom.getName()
                    + "; assign them as its " + teacher.getDepartment() + " teacher first");
        }
        Optional<Classroom> otherClass = classroomRepository.findByClassTeacherId(teacher.getId())
                .filter(other -> !other.getId().equals(classroom.getId()));
        if (otherClass.isPresent()) {
            throw new InvalidAssignmentException(name(teacher) + " is already the class teacher of "
                    + otherClass.get().getName() + "; a teacher can be class teacher of only one class");
        }

        classroom.setClassTeacher(teacher);
        classroomRepository.flush();
        return toAssignments(classroom);
    }

    /** Checks every class: all three subjects covered by a teacher of that department, and a class teacher who teaches it. */
    public AssignmentReport validateAssignments() {
        Map<Long, List<SubjectTeacher>> byClassroom = subjectTeacherRepository.findAllWithClassroomAndTeacher().stream()
                .collect(Collectors.groupingBy(st -> st.getClassroom().getId()));

        List<String> problems = new ArrayList<>();
        for (Classroom classroom : classroomRepository.findAllWithClassTeacher()) {
            List<SubjectTeacher> assignments = byClassroom.getOrDefault(classroom.getId(), List.of());
            for (String subject : Departments.ALL) {
                if (assignments.stream().noneMatch(st -> st.getDepartment().equals(subject))) {
                    problems.add(classroom.getName() + " has no " + subject + " teacher");
                }
            }
            for (SubjectTeacher st : assignments) {
                if (!st.getDepartment().equals(st.getTeacher().getDepartment())) {
                    problems.add(classroom.getName() + ": " + name(st.getTeacher()) + " teaches " + st.getDepartment()
                            + " but belongs to " + st.getTeacher().getDepartment());
                }
            }
            Teacher classTeacher = classroom.getClassTeacher();
            if (classTeacher == null) {
                problems.add(classroom.getName() + " has no class teacher");
            } else if (assignments.stream().noneMatch(st -> st.getTeacher().getId().equals(classTeacher.getId()))) {
                problems.add(classroom.getName() + ": class teacher " + name(classTeacher) + " doesn't teach the class");
            }
        }
        return AssignmentReport.of(problems);
    }

    private ClassroomAssignments toAssignments(Classroom classroom) {
        Map<String, Teacher> bySubject = subjectTeacherRepository.findByClassroomId(classroom.getId()).stream()
                .collect(Collectors.toMap(SubjectTeacher::getDepartment, SubjectTeacher::getTeacher));
        Map<String, TeacherRef> subjects = new LinkedHashMap<>();
        Departments.ALL.forEach(subject -> subjects.put(subject, TeacherRef.from(bySubject.get(subject))));
        return new ClassroomAssignments(classroom.getName(), TeacherRef.from(classroom.getClassTeacher()), subjects);
    }

    private Classroom findClassroom(String className) {
        return classroomRepository.findByName(className).orElseThrow(() -> NotFoundException.classroom(className));
    }

    private Teacher findTeacher(Long teacherId) {
        return teacherRepository.findById(teacherId).orElseThrow(() -> NotFoundException.teacher(teacherId));
    }

    private static boolean isClassTeacher(Classroom classroom, Teacher teacher) {
        return classroom.getClassTeacher() != null && Objects.equals(classroom.getClassTeacher().getId(), teacher.getId());
    }

    private static String name(Teacher teacher) {
        return teacher.getFirstName() + " " + teacher.getLastName();
    }
}
