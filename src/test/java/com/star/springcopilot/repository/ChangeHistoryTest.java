package com.star.springcopilot.repository;

import com.star.springcopilot.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Plain SQL on purpose: the history must also catch changes that don't go through the application. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@Transactional
class ChangeHistoryTest {

    @Autowired JdbcTemplate jdbc;

    /** Each change as "table action oldName newName", oldest first. */
    private List<String> history() {
        return jdbc.queryForList("""
                SELECT concat_ws(' ', table_name, action,
                                 coalesce(old_row ->> 'first_name', '-'), coalesce(new_row ->> 'first_name', '-'))
                FROM change_history ORDER BY id""", String.class);
    }

    @Test
    void seedDataIsNotRecorded() {
        assertThat(history()).isEmpty();
    }

    @Test
    void recordsInsertUpdateAndDelete() {
        jdbc.update("INSERT INTO teacher (first_name, last_name, department) VALUES ('Asha', 'Rao', 'Science')");
        jdbc.update("UPDATE teacher SET first_name = 'Usha' WHERE last_name = 'Rao'");
        jdbc.update("DELETE FROM teacher WHERE last_name = 'Rao'");

        assertThat(history()).containsExactly(
                "teacher INSERT - Asha",
                "teacher UPDATE Asha Usha",
                "teacher DELETE Usha -");
    }

    @Test
    void keepsTheWholeRowOfARemovedStudent() {
        jdbc.update("DELETE FROM student WHERE id = 1");

        assertThat(history()).containsExactly("student DELETE Aarav -");
        assertThat(jdbc.queryForObject("SELECT old_row ->> 'last_name' FROM change_history", String.class)).isEqualTo("Patel");
    }

    @Test
    void ignoresUpdatesThatChangeNothing() {
        jdbc.update("UPDATE student SET first_name = first_name");

        assertThat(history()).isEmpty();
    }

    @Test
    void everyClassroomTableIsTracked() {
        assertThat(jdbc.queryForList("""
                SELECT event_object_table FROM information_schema.triggers
                WHERE trigger_name = 'record_update' ORDER BY 1""", String.class))
                .containsExactly("address", "classroom", "student", "subject_teacher", "teacher");
    }
}
