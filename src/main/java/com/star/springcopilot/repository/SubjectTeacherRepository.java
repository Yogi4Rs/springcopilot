package com.star.springcopilot.repository;

import com.star.springcopilot.entities.SubjectTeacher;
import com.star.springcopilot.entities.SubjectTeacherId;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface SubjectTeacherRepository extends JpaRepository<SubjectTeacher, SubjectTeacherId> {

    /** The Maths, Science and English teachers of a class (and so of every student in it). */
    @EntityGraph(attributePaths = "teacher")
    List<SubjectTeacher> findByClassroomId(Long classroomId);

    /** Every class a teacher teaches. */
    @EntityGraph(attributePaths = "classroom")
    List<SubjectTeacher> findByTeacherId(Long teacherId);

    boolean existsByClassroomIdAndTeacherId(Long classroomId, Long teacherId);

    /** All assignments with classroom and teacher loaded in one query. */
    @Query("select st from SubjectTeacher st join fetch st.classroom join fetch st.teacher")
    List<SubjectTeacher> findAllWithClassroomAndTeacher();
}
