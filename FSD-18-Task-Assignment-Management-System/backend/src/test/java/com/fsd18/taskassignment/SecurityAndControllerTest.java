package com.fsd18.taskassignment;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fsd18.taskassignment.model.User;
import com.fsd18.taskassignment.model.enums.Role;
import com.fsd18.taskassignment.repository.AssignmentRepository;
import com.fsd18.taskassignment.repository.TaskRepository;
import com.fsd18.taskassignment.repository.UserRepository;
import com.fsd18.taskassignment.security.JwtService;
import com.fsd18.taskassignment.security.UserPrincipal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.mongo.MongoAutoConfiguration,org.springframework.boot.autoconfigure.data.mongo.MongoDataAutoConfiguration"
})
@AutoConfigureMockMvc
class SecurityAndControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private TaskRepository taskRepository;

    @MockitoBean
    private AssignmentRepository assignmentRepository;

    @MockitoBean
    private MongoTemplate mongoTemplate;

    @Test
    void unauthenticatedRequestsReturn401() throws Exception {
        mockMvc.perform(get("/api/tasks"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void memberCannotCreateTasksOrViewAllTasks() throws Exception {
        User member = User.builder()
                .id("u-member")
                .name("Member")
                .email("member@example.com")
                .role(Role.MEMBER)
                .createdAt(Instant.now())
                .build();
        when(userRepository.findById("u-member")).thenReturn(Optional.of(member));
        String token = jwtService.generateToken(new UserPrincipal(member));

        mockMvc.perform(get("/api/tasks")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());

        LocalDate today = LocalDate.now();
        String body = """
                {
                  "title": "Blocked Task",
                  "description": "Member attempt",
                  "startDate": "%s",
                  "deadline": "%s"
                }
                """.formatted(today, today.plusDays(1));

        mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isForbidden());
    }

    @Test
    void managerReceives400WhenDeadlinePrecedesAssignmentDate() throws Exception {
        User manager = User.builder()
                .id("u-manager")
                .name("Manager")
                .email("manager@example.com")
                .role(Role.MANAGER)
                .createdAt(Instant.now())
                .build();
        when(userRepository.findById("u-manager")).thenReturn(Optional.of(manager));
        String token = jwtService.generateToken(new UserPrincipal(manager));

        LocalDate today = LocalDate.now();
        String body = """
                {
                  "title": "Late Deadline Task",
                  "description": "Invalid date rule test",
                  "startDate": "%s",
                  "deadline": "%s",
                  "assignmentDate": "%s"
                }
                """.formatted(today, today.plusDays(1), today.plusDays(3));

        mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Task deadline must not be earlier than its assignment date"));
    }
}
