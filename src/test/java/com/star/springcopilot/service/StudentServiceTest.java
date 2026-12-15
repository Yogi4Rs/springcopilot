package com.star.springcopilot.service;

import com.star.springcopilot.dto.PageResponse;
import com.star.springcopilot.dto.StudentSummary;
import com.star.springcopilot.entities.Classroom;
import com.star.springcopilot.exception.NotFoundException;
import com.star.springcopilot.repository.ClassroomRepository;
import com.star.springcopilot.repository.StudentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Optional;

import static com.star.springcopilot.service.TestData.classroom;
import static com.star.springcopilot.service.TestData.student;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StudentServiceTest {

    @Mock StudentRepository studentRepository;
    @Mock ClassroomRepository classroomRepository;
    @InjectMocks StudentService service;

    Classroom c9a = classroom(1, "9A", 9, "A");

    @Test
    void requestsThePageOrderedByIdAndMapsTheResult() {
        PageRequest expected = PageRequest.of(2, 5, Sort.by("id"));
        when(studentRepository.findAll(expected))
                .thenReturn(new PageImpl<>(List.of(student(11, "Arjun", "Kumar", c9a)), expected, 80));

        PageResponse<StudentSummary> page = service.getStudents(2, 5);

        assertThat(page.page()).isEqualTo(2);
        assertThat(page.size()).isEqualTo(5);
        assertThat(page.totalElements()).isEqualTo(80);
        assertThat(page.totalPages()).isEqualTo(16);
        assertThat(page.first()).isFalse();
        assertThat(page.last()).isFalse();
        StudentSummary s = page.content().getFirst();
        assertThat(s.firstName()).isEqualTo("Arjun");
        assertThat(s.className()).isEqualTo("9A");
        assertThat(s.address().city()).isEqualTo("Bengaluru");
    }

    @ParameterizedTest(name = "page={0}, size={1} -> {2}")
    @CsvSource({
            "-1, 10, page must be 0 or more",
            "0,  0,  size must be between 1 and 50",
            "0,  51, size must be between 1 and 50"
    })
    void rejectsInvalidPaging(int page, int size, String message) {
        assertThatThrownBy(() -> service.getStudents(page, size))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(message);
        verifyNoInteractions(studentRepository);
    }

    @Test
    void acceptsTheLargestAllowedPageSize() {
        when(studentRepository.findAll(any(PageRequest.class))).thenReturn(new PageImpl<>(List.of()));

        assertThat(service.getStudents(0, StudentService.MAX_PAGE_SIZE).content()).isEmpty();
    }

    @Test
    void listsStudentsOfAClass() {
        when(classroomRepository.findByName("9A")).thenReturn(Optional.of(c9a));
        when(studentRepository.findByClassroomIdOrderByLastNameAscFirstNameAsc(1L)).thenReturn(List.of(
                student(4, "Sophia", "Brown", c9a), student(1, "Aarav", "Patel", c9a)));

        assertThat(service.getStudentsInClass("9A"))
                .extracting(StudentSummary::lastName)
                .containsExactly("Brown", "Patel");
    }

    @Test
    void unknownClassIsNotFound() {
        when(classroomRepository.findByName("12Z")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getStudentsInClass("12Z"))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Class '12Z' does not exist");
    }
}
