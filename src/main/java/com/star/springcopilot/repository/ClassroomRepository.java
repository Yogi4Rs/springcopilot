package com.star.springcopilot.repository;

import com.star.springcopilot.entities.Classroom;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface ClassroomRepository extends JpaRepository<Classroom, Long> {

    Optional<Classroom> findByName(String name);

    /** The class this teacher is class (homeroom) teacher of, if any. */
    Optional<Classroom> findByClassTeacherId(Long teacherId);

    /** All classrooms, ordered by grade and section, with their class teacher loaded. */
    @Query("select c from Classroom c left join fetch c.classTeacher order by c.grade, c.section")
    List<Classroom> findAllWithClassTeacher();
}
