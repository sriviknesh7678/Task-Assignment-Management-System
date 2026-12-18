package com.fsd18.taskassignment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fsd18.taskassignment.dto.task.AssignmentResponseDto;
import com.fsd18.taskassignment.dto.task.CreateAssignmentDto;
import com.fsd18.taskassignment.dto.task.CreateTaskDto;
import com.fsd18.taskassignment.dto.task.TaskResponseDto;
import com.fsd18.taskassignment.dto.task.UpdateProgressDto;
import com.fsd18.taskassignment.exception.BadRequestException;
import com.fsd18.taskassignment.exception.ForbiddenException;
import com.fsd18.taskassignment.model.Assignment;
import com.fsd18.taskassignment.model.TaskItem;
import com.fsd18.taskassignment.model.User;
import com.fsd18.taskassignment.model.enums.ProgressStatus;
import com.fsd18.taskassignment.model.enums.Role;
import com.fsd18.taskassignment.model.enums.TaskStatus;
import com.fsd18.taskassignment.repository.AssignmentRepository;
import com.fsd18.taskassignment.repository.TaskRepository;
import com.fsd18.taskassignment.repository.UserRepository;
import com.fsd18.taskassignment.security.UserPrincipal;
import com.fsd18.taskassignment.service.TaskAssignmentService;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TaskAssignmentServiceTest {

    @Mock
    private TaskRepository taskRepository;

    @Mock
    private AssignmentRepository assignmentRepository;

    @Mock
    private UserRepository userRepository;

    private TaskAssignmentService service;
    private User manager;
    private User member;
    private User otherMember;

    @BeforeEach
    void setUp() {
        service = new TaskAssignmentService(taskRepository, assignmentRepository, userRepository);
        manager = User.builder()
                .id("mgr-1")
                .name("Maya Manager")
                .email("maya@example.com")
                .role(Role.MANAGER)
                .createdAt(Instant.now())
                .build();
        member = User.builder()
                .id("mem-1")
                .name("Sam Member")
                .email("sam@example.com")
                .role(Role.MEMBER)
                .createdAt(Instant.now())
                .build();
        otherMember = User.builder()
                .id("mem-2")
                .name("Tina Member")
                .email("tina@example.com")
                .role(Role.MEMBER)
                .createdAt(Instant.now())
                .build();
    }

    @Test
    void rejectsTaskCreationWhenDeadlineIsEarlierThanAssignmentDate() {
        when(userRepository.findById("mgr-1")).thenReturn(Optional.of(manager));

        LocalDate today = LocalDate.now();
        CreateTaskDto dto = new CreateTaskDto(
                "Invalid Schedule Task",
                "Deadline precedes assignment date",
                today.minusDays(5),
                today.minusDays(1),
                "mem-1",
                today);

        assertThrows(BadRequestException.class, () -> service.createTask(dto, new UserPrincipal(manager)));
        verify(taskRepository, never()).save(any());
    }

    @Test
    void rejectsTaskCreationWhenDeadlineIsEarlierThanDefaultTodayAssignmentDate() {
        when(userRepository.findById("mgr-1")).thenReturn(Optional.of(manager));

        LocalDate today = LocalDate.now();
        CreateTaskDto dto = new CreateTaskDto(
                "Past Deadline Task",
                "Deadline in past relative to today",
                today.minusDays(3),
                today.minusDays(1),
                null,
                null);

        assertThrows(BadRequestException.class, () -> service.createTask(dto, new UserPrincipal(manager)));
        verify(taskRepository, never()).save(any());
    }

    @Test
    void managerCanCreateAndAssignTaskWithValidDates() {
        when(userRepository.findById("mgr-1")).thenReturn(Optional.of(manager));
        when(userRepository.findById("mem-1")).thenReturn(Optional.of(member));
        when(taskRepository.save(any(TaskItem.class))).thenAnswer(inv -> {
            TaskItem t = inv.getArgument(0);
            t.setId("task-100");
            return t;
        });
        when(assignmentRepository.save(any(Assignment.class))).thenAnswer(inv -> {
            Assignment a = inv.getArgument(0);
            a.setId("assign-200");
            return a;
        });

        LocalDate today = LocalDate.now();
        CreateTaskDto dto = new CreateTaskDto(
                "Implement JWT Security",
                "Protect endpoints with role checks",
                today,
                today.plusDays(4),
                "mem-1",
                today);

        TaskResponseDto result = service.createTask(dto, new UserPrincipal(manager));
        assertEquals("task-100", result.id());
        assertEquals(1, result.assignments().size());
        assertEquals("mem-1", result.assignments().get(0).memberId());
    }

    @Test
    void rejectsSeparateAssignmentWhenDeadlineIsEarlierThanAssignmentDate() {
        LocalDate today = LocalDate.now();
        TaskItem task = TaskItem.builder()
                .id("task-1")
                .title("Deploy Backend")
                .startDate(today)
                .deadline(today.plusDays(2))
                .status(TaskStatus.PENDING)
                .createdBy("mgr-1")
                .build();

        when(userRepository.findById("mgr-1")).thenReturn(Optional.of(manager));
        when(taskRepository.findById("task-1")).thenReturn(Optional.of(task));
        when(userRepository.findById("mem-1")).thenReturn(Optional.of(member));

        CreateAssignmentDto dto = new CreateAssignmentDto("task-1", "mem-1", today.plusDays(3));
        assertThrows(BadRequestException.class, () -> service.assignTask(dto, new UserPrincipal(manager)));
        verify(assignmentRepository, never()).save(any());
    }

    @Test
    void memberCannotUpdateAnotherMembersAssignment() {
        Assignment otherAssignment = Assignment.builder()
                .id("a-9")
                .taskId("task-1")
                .memberId("mem-2")
                .assignedBy("mgr-1")
                .progressStatus(ProgressStatus.ASSIGNED)
                .build();

        when(userRepository.findById("mem-1")).thenReturn(Optional.of(member));
        when(assignmentRepository.findById("a-9")).thenReturn(Optional.of(otherAssignment));

        assertThrows(ForbiddenException.class, () ->
                service.updateProgress("a-9", new UpdateProgressDto(ProgressStatus.COMPLETED, "Done"),
                        new UserPrincipal(member)));
    }

    @Test
    void memberCanUpdateOwnAssignmentAndSyncTaskStatus() {
        LocalDate today = LocalDate.now();
        TaskItem task = TaskItem.builder()
                .id("task-1")
                .title("Write Tests")
                .startDate(today)
                .deadline(today.plusDays(2))
                .status(TaskStatus.PENDING)
                .createdBy("mgr-1")
                .build();
        Assignment assignment = Assignment.builder()
                .id("a-1")
                .taskId("task-1")
                .memberId("mem-1")
                .assignedBy("mgr-1")
                .assignmentDate(today)
                .progressStatus(ProgressStatus.ASSIGNED)
                .build();

        when(userRepository.findById("mem-1")).thenReturn(Optional.of(member));
        when(userRepository.findById("mgr-1")).thenReturn(Optional.of(manager));
        when(assignmentRepository.findById("a-1")).thenReturn(Optional.of(assignment));
        when(assignmentRepository.save(any(Assignment.class))).thenAnswer(inv -> inv.getArgument(0));
        when(taskRepository.findById("task-1")).thenReturn(Optional.of(task));
        when(assignmentRepository.findByTaskId("task-1")).thenReturn(List.of(assignment));

        AssignmentResponseDto updated = service.updateProgress(
                "a-1", new UpdateProgressDto(ProgressStatus.COMPLETED, "All tests green"), new UserPrincipal(member));

        assertEquals(ProgressStatus.COMPLETED, updated.progressStatus());
        assertEquals(TaskStatus.COMPLETED, task.getStatus());
        verify(taskRepository).save(task);
    }
}
