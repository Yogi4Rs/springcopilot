package com.star.springcopilot.repository;

import com.star.springcopilot.entities.Student;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StudentRepository extends JpaRepository<Student, Long> {

    /** Paged list with classroom and address loaded in the same query (no N+1). */
    @Override
    @EntityGraph(attributePaths = {"classroom", "address"})
    Page<Student> findAll(Pageable pageable);

    @EntityGraph(attributePaths = {"classroom", "address"})
    List<Student> findByClassroomIdOrderByLastNameAscFirstNameAsc(Long classroomId);
}
