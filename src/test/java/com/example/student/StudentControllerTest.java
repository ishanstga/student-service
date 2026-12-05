package com.example.student;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(StudentController.class)
class StudentControllerTest {

    private static final String VALID_JSON = """
            {"firstName":"Ada","lastName":"Lovelace","email":"ada@example.com","course":"Mathematics"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private StudentRepository repository;

    private Student sample(Long id) {
        Student s = new Student();
        s.setId(id);
        s.setFirstName("Ada");
        s.setLastName("Lovelace");
        s.setEmail("ada@example.com");
        s.setCourse("Mathematics");
        return s;
    }

    @Test
    void createReturns201AndSavedStudent() throws Exception {
        when(repository.save(any(Student.class))).thenAnswer(inv -> {
            Student s = inv.getArgument(0);
            s.setId(1L);
            return s;
        });

        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("ada@example.com"));
    }

    @Test
    void createWithInvalidEmailReturns400() throws Exception {
        String invalid = """
                {"firstName":"Ada","lastName":"Lovelace","email":"not-an-email","course":"Math"}
                """;

        mockMvc.perform(post("/api/students")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalid))
                .andExpect(status().isBadRequest());

        verify(repository, never()).save(any(Student.class));
    }

    @Test
    void findAllReturnsList() throws Exception {
        when(repository.findAll()).thenReturn(List.of(sample(1L), sample(2L)));

        mockMvc.perform(get("/api/students"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void findByIdReturnsStudent() throws Exception {
        when(repository.findById(1L)).thenReturn(Optional.of(sample(1L)));

        mockMvc.perform(get("/api/students/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Ada"));
    }

    @Test
    void findByIdUnknownReturns404() throws Exception {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/students/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateChangesFields() throws Exception {
        when(repository.findById(1L)).thenReturn(Optional.of(sample(1L)));
        when(repository.save(any(Student.class))).thenAnswer(inv -> inv.getArgument(0));

        String updated = """
                {"firstName":"Ada","lastName":"Lovelace","email":"ada@example.com","course":"Computer Science"}
                """;

        mockMvc.perform(put("/api/students/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updated))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.course").value("Computer Science"));
    }

    @Test
    void deleteReturns204() throws Exception {
        when(repository.existsById(1L)).thenReturn(true);

        mockMvc.perform(delete("/api/students/1"))
                .andExpect(status().isNoContent());

        verify(repository).deleteById(1L);
    }

    @Test
    void deleteUnknownReturns404() throws Exception {
        when(repository.existsById(99L)).thenReturn(false);

        mockMvc.perform(delete("/api/students/99"))
                .andExpect(status().isNotFound());

        verify(repository, never()).deleteById(any());
    }
}
