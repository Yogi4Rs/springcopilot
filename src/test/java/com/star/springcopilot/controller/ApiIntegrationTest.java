package com.star.springcopilot.controller;

import com.star.springcopilot.TestcontainersConfiguration;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end tests of the REST API against a real PostgreSQL (Testcontainers) loaded with the seed data
 * from db/data.sql. Each test runs in a transaction that is rolled back, so changes never leak between tests.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
class ApiIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;

    @Nested
    class Teachers {

        @Test
        void listsAllTeachersWithSubjectClassesAndClassTeacherStatus() throws Exception {
            mvc.perform(get("/api/teachers"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(9)))
                    // sorted by subject, then last name
                    .andExpect(jsonPath("$[0].firstName").value("Priya"))
                    .andExpect(jsonPath("$[?(@.firstName == 'Priya')].subject", contains("English")))
                    .andExpect(jsonPath("$[?(@.firstName == 'Priya')].classTeacher", contains(true)))
                    .andExpect(jsonPath("$[?(@.firstName == 'Priya')].classTeacherOf", contains("9A")))
                    .andExpect(jsonPath("$[?(@.firstName == 'Anita')].classesTaught[*]", contains("9A", "10B")))
                    .andExpect(jsonPath("$[?(@.firstName == 'Anita')].classTeacher", contains(false)))
                    .andExpect(jsonPath("$[?(@.classTeacher == true)].classTeacherOf", contains("9A", "10B", "9B", "10A")));
        }
    }

    @Nested
    class Students {

        @Test
        void firstPage() throws Exception {
            mvc.perform(get("/api/students").param("page", "0").param("size", "5"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(5)))
                    .andExpect(jsonPath("$.content[0].id").value(1))
                    .andExpect(jsonPath("$.content[0].firstName").value("Aarav"))
                    .andExpect(jsonPath("$.content[0].className").value("9A"))
                    .andExpect(jsonPath("$.content[0].address.city", notNullValue()))
                    .andExpect(jsonPath("$.page").value(0))
                    .andExpect(jsonPath("$.size").value(5))
                    .andExpect(jsonPath("$.totalElements").value(80))
                    .andExpect(jsonPath("$.totalPages").value(16))
                    .andExpect(jsonPath("$.first").value(true))
                    .andExpect(jsonPath("$.last").value(false));
        }

        @Test
        void defaultsToTenPerPage() throws Exception {
            mvc.perform(get("/api/students"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(10)))
                    .andExpect(jsonPath("$.totalPages").value(8));
        }

        @Test
        void lastPage() throws Exception {
            mvc.perform(get("/api/students").param("page", "7").param("size", "10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(10)))
                    .andExpect(jsonPath("$.content[9].id").value(80))
                    .andExpect(jsonPath("$.last").value(true));
        }

        @Test
        void pageBeyondTheEndIsEmpty() throws Exception {
            mvc.perform(get("/api/students").param("page", "8").param("size", "10"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(0)));
        }

        @Test
        void rejectsInvalidPaging() throws Exception {
            mvc.perform(get("/api/students").param("size", "51"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value("size must be between 1 and 50"));
            mvc.perform(get("/api/students").param("page", "-1"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").value("page must be 0 or more"));
        }

        @Test
        void listsEveryStudentOfAClassByLastName() throws Exception {
            mvc.perform(get("/api/classrooms/10B/students"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(20)))
                    .andExpect(jsonPath("$[*].className", everyItem(is("10B"))))
                    .andExpect(jsonPath("$[0].lastName").value("Agarwal"));
        }

        @Test
        void unknownClassIsNotFound() throws Exception {
            mvc.perform(get("/api/classrooms/12Z/students"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.detail").value("Class '12Z' does not exist"));
        }
    }

    @Nested
    class Assignments {

        @Test
        void showsAClassesTeachers() throws Exception {
            mvc.perform(get("/api/classrooms/9A/teachers"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.classTeacher.name").value("Priya Nair"))
                    .andExpect(jsonPath("$.subjectTeachers.Mathematics.name").value("Anita Sharma"))
                    .andExpect(jsonPath("$.subjectTeachers.Science.name").value("David Miller"))
                    .andExpect(jsonPath("$.subjectTeachers.English.name").value("Priya Nair"));
        }

        @Test
        void seedDataIsValid() throws Exception {
            mvc.perform(get("/api/classrooms/validation"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.valid").value(true))
                    .andExpect(jsonPath("$.problems", hasSize(0)));
        }

        @Test
        void validationReportsBrokenAssignments() throws Exception {
            jdbc.update("delete from subject_teacher where classroom_id = 3 and department = 'English'");
            jdbc.update("update classroom set class_teacher_id = null where id = 4");

            mvc.perform(get("/api/classrooms/validation"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.valid").value(false))
                    .andExpect(jsonPath("$.problems", contains("10A has no English teacher", "10B has no class teacher")));
        }

        @Test
        void changeClassTeacherThenReplaceTheFormerOneAsSubjectTeacher() throws Exception {
            mvc.perform(put("/api/classrooms/9A/class-teacher/1"))  // Anita
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.classTeacher.name").value("Anita Sharma"));

            mvc.perform(put("/api/classrooms/9A/subject-teachers/9"))  // Michael replaces Priya for English
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.subjectTeachers.English.name").value("Michael Turner"));

            mvc.perform(get("/api/teachers"))
                    .andExpect(jsonPath("$[?(@.firstName == 'Priya')].classesTaught[*]", hasSize(0)))
                    .andExpect(jsonPath("$[?(@.firstName == 'Priya')].classTeacher", contains(false)))
                    .andExpect(jsonPath("$[?(@.firstName == 'Anita')].classTeacherOf", contains("9A")))
                    .andExpect(jsonPath("$[?(@.firstName == 'Michael')].classesTaught[*]", contains("9A", "10A")));

            mvc.perform(get("/api/classrooms/validation")).andExpect(jsonPath("$.valid").value(true));
        }

        @Test
        void classTeacherMustTeachTheClass() throws Exception {
            mvc.perform(put("/api/classrooms/9A/class-teacher/5"))  // Laura teaches only 10A
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.detail").value("Laura Bennett doesn't teach 9A; assign them as its Mathematics teacher first"));
        }

        @Test
        void teacherCanBeClassTeacherOfOnlyOneClass() throws Exception {
            mvc.perform(put("/api/classrooms/9B/class-teacher/8"))  // Kavitha teaches 9B but is class teacher of 10B
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.detail", containsString("already the class teacher of 10B")));
        }

        @Test
        void classTeacherCannotBeReplacedAsSubjectTeacher() throws Exception {
            mvc.perform(put("/api/classrooms/9A/subject-teachers/9"))  // Michael would replace Priya (9A class teacher)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.detail", containsString("Priya Nair is the class teacher of 9A")));

            mvc.perform(get("/api/classrooms/9A/teachers"))
                    .andExpect(jsonPath("$.subjectTeachers.English.name").value("Priya Nair"));
        }

        @Test
        void unknownTeacherIsNotFound() throws Exception {
            mvc.perform(put("/api/classrooms/9A/class-teacher/999"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.detail").value("Teacher 999 does not exist"));
        }
    }
}
