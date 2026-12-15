package com.star.springcopilot.controller;

import com.star.springcopilot.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restdocs.test.autoconfigure.AutoConfigureRestDocs;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.restdocs.mockmvc.RestDocumentationResultHandler;
import org.springframework.restdocs.payload.FieldDescriptor;
import org.springframework.restdocs.payload.JsonFieldType;
import org.springframework.restdocs.snippet.Snippet;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Stream;

import static org.springframework.restdocs.mockmvc.MockMvcRestDocumentation.document;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.delete;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.get;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.post;
import static org.springframework.restdocs.mockmvc.RestDocumentationRequestBuilders.put;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessRequest;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.preprocessResponse;
import static org.springframework.restdocs.operation.preprocess.Preprocessors.prettyPrint;
import static org.springframework.restdocs.payload.PayloadDocumentation.fieldWithPath;
import static org.springframework.restdocs.payload.PayloadDocumentation.requestFields;
import static org.springframework.restdocs.payload.PayloadDocumentation.responseFields;
import static org.springframework.restdocs.payload.PayloadDocumentation.subsectionWithPath;
import static org.springframework.restdocs.request.RequestDocumentation.parameterWithName;
import static org.springframework.restdocs.request.RequestDocumentation.pathParameters;
import static org.springframework.restdocs.request.RequestDocumentation.queryParameters;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Generates the Spring REST Docs snippets (target/generated-snippets) used by src/docs/asciidoc/index.adoc.
 * Every response field must be documented, so an undocumented API change makes these tests fail.
 */
@SpringBootTest
@AutoConfigureMockMvc
@AutoConfigureRestDocs
@Import(TestcontainersConfiguration.class)
@Transactional
@WithMockUser(roles = "admin")  // what each role may do is covered by SecurityTest
class ApiDocumentationTest {

    @Autowired MockMvc mvc;

    private static RestDocumentationResultHandler doc(String name, Snippet... snippets) {
        return document(name, preprocessRequest(prettyPrint()), preprocessResponse(prettyPrint()), snippets);
    }

    /** Fields of one student, prefixed with e.g. "[]." or "content[].". */
    private static List<FieldDescriptor> studentFields(String prefix) {
        return List.of(
                fieldWithPath(prefix + "id").description("Student id"),
                fieldWithPath(prefix + "firstName").description("First name"),
                fieldWithPath(prefix + "lastName").description("Last name"),
                fieldWithPath(prefix + "className").description("Class the student is in, e.g. `9A`"),
                fieldWithPath(prefix + "address").description("Home address").optional().type(JsonFieldType.OBJECT),
                fieldWithPath(prefix + "address.doorNumber").description("Door number").optional().type(JsonFieldType.STRING),
                fieldWithPath(prefix + "address.place").description("Area / locality").optional().type(JsonFieldType.STRING),
                fieldWithPath(prefix + "address.city").description("City").optional().type(JsonFieldType.STRING));
    }

    private static final List<FieldDescriptor> CLASSROOM_ASSIGNMENT_FIELDS = List.of(
            fieldWithPath("className").description("Class name"),
            fieldWithPath("classTeacher").description("Class (homeroom) teacher, or null if none").optional().type(JsonFieldType.OBJECT),
            fieldWithPath("classTeacher.id").description("Teacher id").optional().type(JsonFieldType.NUMBER),
            fieldWithPath("classTeacher.name").description("Teacher's full name").optional().type(JsonFieldType.STRING),
            subsectionWithPath("subjectTeachers")
                    .description("Subject (`Mathematics`, `Science`, `English`) to the teacher of it, each `{id, name}` or null"));

    private static final List<FieldDescriptor> PROBLEM_FIELDS = List.of(
            fieldWithPath("type").description("Problem type URI").optional().type(JsonFieldType.STRING),
            fieldWithPath("title").description("HTTP status text"),
            fieldWithPath("status").description("HTTP status code"),
            fieldWithPath("detail").description("Why the request was rejected"),
            fieldWithPath("instance").description("Request path").optional().type(JsonFieldType.STRING));

    private static final List<FieldDescriptor> NEW_ADDRESS_FIELDS = List.of(
            fieldWithPath("address").description("Home address; leave out if unknown").optional().type(JsonFieldType.OBJECT),
            fieldWithPath("address.doorNumber").description("Door number, up to 20 characters"),
            fieldWithPath("address.place").description("Area / locality, up to 100 characters"),
            fieldWithPath("address.city").description("City, up to 100 characters"));

    @Test
    void addTeacher() throws Exception {
        mvc.perform(post("/api/teachers").contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName": "Asha", "lastName": "Rao", "subject": "Science",
                         "address": {"doorNumber": "12", "place": "Jayanagar", "city": "Bengaluru"}}"""))
                .andExpect(status().isCreated())
                .andDo(doc("teacher-add", requestFields(
                        fieldWithPath("firstName").description("First name, up to 50 characters"),
                        fieldWithPath("lastName").description("Last name, up to 50 characters"),
                        fieldWithPath("subject").description("`Mathematics`, `Science` or `English`"))
                        .and(NEW_ADDRESS_FIELDS)));
    }

    @Test
    void removeTeacherRefused() throws Exception {
        mvc.perform(delete("/api/teachers/{id}", 1))
                .andExpect(status().isConflict())
                .andDo(doc("teacher-remove-refused",
                        pathParameters(parameterWithName("id").description("Teacher id")),
                        responseFields(PROBLEM_FIELDS)));
    }

    @Test
    void addStudent() throws Exception {
        mvc.perform(post("/api/students").contentType(MediaType.APPLICATION_JSON).content("""
                        {"firstName": "Meera", "lastName": "Joshi", "className": "9B",
                         "address": {"doorNumber": "7", "place": "Indiranagar", "city": "Bengaluru"}}"""))
                .andExpect(status().isCreated())
                .andDo(doc("student-add",
                        requestFields(
                                fieldWithPath("firstName").description("First name, up to 50 characters"),
                                fieldWithPath("lastName").description("Last name, up to 50 characters"),
                                fieldWithPath("className").description("An existing class, e.g. `9B`"))
                                .and(NEW_ADDRESS_FIELDS),
                        responseFields(studentFields(""))));
    }

    @Test
    void removeStudent() throws Exception {
        mvc.perform(delete("/api/students/{id}", 1))
                .andExpect(status().isNoContent())
                .andDo(doc("student-remove", pathParameters(parameterWithName("id").description("Student id"))));
    }

    @Test
    void listTeachers() throws Exception {
        mvc.perform(get("/api/teachers"))
                .andExpect(status().isOk())
                .andDo(doc("teachers-list", responseFields(
                        fieldWithPath("[].id").description("Teacher id"),
                        fieldWithPath("[].firstName").description("First name"),
                        fieldWithPath("[].lastName").description("Last name"),
                        fieldWithPath("[].subject").description("Subject (department) they teach"),
                        fieldWithPath("[].classesTaught").description("Classes they teach that subject to, in grade order"),
                        fieldWithPath("[].classTeacher").description("Whether they are the class (homeroom) teacher of a class"),
                        fieldWithPath("[].classTeacherOf").description("The class they are in charge of, or null")
                                .optional().type(JsonFieldType.STRING))));
    }

    @Test
    void listStudentsPaged() throws Exception {
        List<FieldDescriptor> fields = Stream.concat(
                Stream.of(fieldWithPath("content").description("Students on this page, ordered by id")),
                Stream.concat(studentFields("content[].").stream(), Stream.of(
                        fieldWithPath("page").description("Zero-based page number"),
                        fieldWithPath("size").description("Requested page size"),
                        fieldWithPath("totalElements").description("Number of students in total"),
                        fieldWithPath("totalPages").description("Number of pages at this size"),
                        fieldWithPath("first").description("Whether this is the first page"),
                        fieldWithPath("last").description("Whether this is the last page (hide the Next button)")))).toList();

        mvc.perform(get("/api/students").param("page", "0").param("size", "3"))
                .andExpect(status().isOk())
                .andDo(doc("students-page",
                        queryParameters(
                                parameterWithName("page").description("Zero-based page number (default 0)").optional(),
                                parameterWithName("size").description("Students per page, 1 to 50 (default 10)").optional()),
                        responseFields(fields)));
    }

    @Test
    void listStudentsOfClass() throws Exception {
        mvc.perform(get("/api/classrooms/{className}/students", "10B"))
                .andExpect(status().isOk())
                .andDo(doc("classroom-students",
                        pathParameters(parameterWithName("className").description("Class name, e.g. `10B`")),
                        responseFields(studentFields("[]."))));
    }

    @Test
    void classroomTeachers() throws Exception {
        mvc.perform(get("/api/classrooms/{className}/teachers", "9A"))
                .andExpect(status().isOk())
                .andDo(doc("classroom-teachers",
                        pathParameters(parameterWithName("className").description("Class name")),
                        responseFields(CLASSROOM_ASSIGNMENT_FIELDS)));
    }

    @Test
    void assignClassTeacher() throws Exception {
        mvc.perform(put("/api/classrooms/{className}/class-teacher/{teacherId}", "9A", 1))
                .andExpect(status().isOk())
                .andDo(doc("assign-class-teacher",
                        pathParameters(
                                parameterWithName("className").description("Class name"),
                                parameterWithName("teacherId").description("Teacher who becomes the class teacher; must already teach the class "
                                        + "and not be class teacher of another class")),
                        responseFields(CLASSROOM_ASSIGNMENT_FIELDS)));
    }

    @Test
    void assignSubjectTeacher() throws Exception {
        mvc.perform(put("/api/classrooms/{className}/subject-teachers/{teacherId}", "10A", 4))
                .andExpect(status().isOk())
                .andDo(doc("assign-subject-teacher",
                        pathParameters(
                                parameterWithName("className").description("Class name"),
                                parameterWithName("teacherId").description("Teacher who takes over their own subject in this class")),
                        responseFields(CLASSROOM_ASSIGNMENT_FIELDS)));
    }

    @Test
    void assignmentRejected() throws Exception {
        mvc.perform(put("/api/classrooms/{className}/class-teacher/{teacherId}", "9A", 5))
                .andExpect(status().isConflict())
                .andDo(doc("assignment-rejected", responseFields(PROBLEM_FIELDS)));
    }

    @Test
    void validation() throws Exception {
        mvc.perform(get("/api/classrooms/validation"))
                .andExpect(status().isOk())
                .andDo(doc("assignments-validation", responseFields(
                        fieldWithPath("valid").description("True when no problems were found"),
                        fieldWithPath("problems").description("One message per problem, e.g. `10A has no English teacher`"))));
    }
}
