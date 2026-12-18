package com.fsd18.taskassignment.service;

import com.fsd18.taskassignment.dto.task.AssignmentResponseDto;
import com.fsd18.taskassignment.dto.task.CreateAssignmentDto;
import com.fsd18.taskassignment.dto.task.CreateTaskDto;
import com.fsd18.taskassignment.dto.task.TaskResponseDto;
import com.fsd18.taskassignment.dto.task.UpdateProgressDto;
import com.fsd18.taskassignment.exception.BadRequestException;
import com.fsd18.taskassignment.exception.ConflictException;
import com.fsd18.taskassignment.exception.ForbiddenException;
import com.fsd18.taskassignment.exception.ResourceNotFoundException;
import com.fsd18.taskassignment.mapper.DtoMapper;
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
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class TaskAssignmentService {

    private final TaskRepository tasks;
    private final AssignmentRepository assignments;
    private final UserRepository users;

    public TaskAssignmentService(TaskRepository tasks, AssignmentRepository assignments, UserRepository users) {
        this.tasks = tasks;
        this.assignments = assignments;
        this.users = users;
    }

    public TaskResponseDto createTask(CreateTaskDto dto, UserPrincipal principal) {
        User manager = loadUser(principal.getId());
        requireRole(manager, Role.MANAGER, "Only MANAGER users can create tasks");

        LocalDate assignmentDate = dto.assignmentDate() != null ? dto.assignmentDate() : LocalDate.now();
        validateTaskDates(dto.startDate(), dto.deadline(), assignmentDate);

        User member = null;
        if (dto.memberId() != null && !dto.memberId().isBlank()) {
            member = loadAssigneeMember(dto.memberId().trim());
        }

        Instant now = Instant.now();
        TaskItem task = TaskItem.builder()
                .title(dto.title().trim())
                .description(dto.description() == null ? "" : dto.description().trim())
                .startDate(dto.startDate())
                .deadline(dto.deadline())
                .status(TaskStatus.PENDING)
                .createdBy(manager.getId())
                .createdAt(now)
                .updatedAt(now)
                .build();

        TaskItem savedTask = tasks.save(task);

        List<Assignment> createdAssignments = List.of();
        if (member != null) {
            Assignment assignment = Assignment.builder()
                    .taskId(savedTask.getId())
                    .memberId(member.getId())
                    .assignedBy(manager.getId())
                    .assignmentDate(assignmentDate)
                    .progressStatus(ProgressStatus.ASSIGNED)
                    .progressNote("")
                    .createdAt(now)
                    .updatedAt(now)
                    .build();
            createdAssignments = List.of(assignments.save(assignment));
        }

        Map<String, User> userMap = member != null
                ? Map.of(manager.getId(), manager, member.getId(), member)
                : Map.of(manager.getId(), manager);
        return DtoMapper.task(savedTask, manager, createdAssignments, userMap);
    }

    public AssignmentResponseDto assignTask(CreateAssignmentDto dto, UserPrincipal principal) {
        User manager = loadUser(principal.getId());
        requireRole(manager, Role.MANAGER, "Only MANAGER users can assign tasks");

        TaskItem task = tasks.findById(dto.taskId().trim())
                .orElseThrow(() -> new ResourceNotFoundException("Task not found"));
        User member = loadAssigneeMember(dto.memberId().trim());

        LocalDate assignmentDate = dto.assignmentDate() != null ? dto.assignmentDate() : LocalDate.now();
        if (task.getDeadline().isBefore(assignmentDate)) {
            throw new BadRequestException("Task deadline must not be earlier than its assignment date");
        }

        if (assignments.existsByTaskIdAndMemberId(task.getId(), member.getId())) {
            throw new ConflictException("Task is already assigned to this member");
        }

        Instant now = Instant.now();
        Assignment assignment = Assignment.builder()
                .taskId(task.getId())
                .memberId(member.getId())
                .assignedBy(manager.getId())
                .assignmentDate(assignmentDate)
                .progressStatus(ProgressStatus.ASSIGNED)
                .progressNote("")
                .createdAt(now)
                .updatedAt(now)
                .build();

        return DtoMapper.assignment(assignments.save(assignment), task, member, manager);
    }

    public List<TaskResponseDto> getAllTasks(UserPrincipal principal) {
        User manager = loadUser(principal.getId());
        requireRole(manager, Role.MANAGER, "Only MANAGER users can view all tasks");

        List<TaskItem> allTasks = tasks.findAllByOrderByCreatedAtDesc();
        List<Assignment> allAssignments = assignments.findAllByOrderByCreatedAtDesc();
        Set<String> userIds = new HashSet<>();
        allTasks.forEach(t -> userIds.add(t.getCreatedBy()));
        allAssignments.forEach(a -> {
            userIds.add(a.getMemberId());
            userIds.add(a.getAssignedBy());
        });
        Map<String, User> userById = loadUsersByIds(userIds);

        Map<String, List<Assignment>> byTaskId = allAssignments.stream()
                .collect(Collectors.groupingBy(Assignment::getTaskId));

        return allTasks.stream()
                .map(t -> DtoMapper.task(
                        t,
                        userById.get(t.getCreatedBy()),
                        byTaskId.getOrDefault(t.getId(), List.of()),
                        userById))
                .toList();
    }

    public List<AssignmentResponseDto> getAllAssignments(UserPrincipal principal) {
        User manager = loadUser(principal.getId());
        requireRole(manager, Role.MANAGER, "Only MANAGER users can view all assignments");

        List<Assignment> list = assignments.findAllByOrderByCreatedAtDesc();
        return enrichAssignments(list);
    }

    public List<AssignmentResponseDto> getMyAssignments(UserPrincipal principal) {
        User member = loadUser(principal.getId());
        requireRole(member, Role.MEMBER, "Only MEMBER users can view assigned tasks via member endpoint");

        List<Assignment> list = assignments.findByMemberIdOrderByCreatedAtDesc(member.getId());
        return enrichAssignments(list);
    }

    public AssignmentResponseDto updateProgress(String assignmentId, UpdateProgressDto dto, UserPrincipal principal) {
        User member = loadUser(principal.getId());
        requireRole(member, Role.MEMBER, "Only MEMBER users can update assigned task progress");

        Assignment assignment = assignments.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Assignment not found"));

        if (!member.getId().equals(assignment.getMemberId())) {
            throw new ForbiddenException("You can only update progress on your own assigned tasks");
        }

        Instant now = Instant.now();
        assignment.setProgressStatus(dto.progressStatus());
        assignment.setProgressNote(dto.progressNote() == null ? "" : dto.progressNote().trim());
        assignment.setUpdatedAt(now);
        Assignment saved = assignments.save(assignment);

        TaskItem task = tasks.findById(assignment.getTaskId()).orElse(null);
        if (task != null) {
            syncTaskStatus(task, now);
        }

        User assignedBy = users.findById(saved.getAssignedBy()).orElse(null);
        return DtoMapper.assignment(saved, task, member, assignedBy);
    }

    private void syncTaskStatus(TaskItem task, Instant now) {
        List<Assignment> taskAssignments = assignments.findByTaskId(task.getId());
        if (taskAssignments.isEmpty()) {
            return;
        }
        boolean allCompleted = taskAssignments.stream()
                .allMatch(a -> a.getProgressStatus() == ProgressStatus.COMPLETED);
        boolean anyActive = taskAssignments.stream()
                .anyMatch(a -> a.getProgressStatus() == ProgressStatus.IN_PROGRESS
                        || a.getProgressStatus() == ProgressStatus.COMPLETED);

        TaskStatus nextStatus = allCompleted
                ? TaskStatus.COMPLETED
                : (anyActive ? TaskStatus.IN_PROGRESS : TaskStatus.PENDING);

        if (task.getStatus() != nextStatus) {
            task.setStatus(nextStatus);
            task.setUpdatedAt(now);
            tasks.save(task);
        }
    }

    private List<AssignmentResponseDto> enrichAssignments(List<Assignment> list) {
        if (list.isEmpty()) {
            return List.of();
        }
        Set<String> taskIds = list.stream().map(Assignment::getTaskId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<String> userIds = new HashSet<>();
        list.forEach(a -> {
            userIds.add(a.getMemberId());
            userIds.add(a.getAssignedBy());
        });
        Map<String, TaskItem> taskById = tasks.findAllById(taskIds).stream()
                .collect(Collectors.toMap(TaskItem::getId, Function.identity(), (a, b) -> a));
        Map<String, User> userById = loadUsersByIds(userIds);

        return list.stream()
                .map(a -> DtoMapper.assignment(
                        a,
                        taskById.get(a.getTaskId()),
                        userById.get(a.getMemberId()),
                        userById.get(a.getAssignedBy())))
                .toList();
    }

    private Map<String, User> loadUsersByIds(Collection<String> rawIds) {
        Set<String> ids = rawIds.stream().filter(Objects::nonNull).collect(Collectors.toSet());
        if (ids.isEmpty()) {
            return Map.of();
        }
        return users.findAllById(ids).stream()
                .collect(Collectors.toMap(User::getId, Function.identity(), (a, b) -> a));
    }

    private void validateTaskDates(LocalDate startDate, LocalDate deadline, LocalDate assignmentDate) {
        if (deadline.isBefore(assignmentDate)) {
            throw new BadRequestException("Task deadline must not be earlier than its assignment date");
        }
        if (deadline.isBefore(startDate)) {
            throw new BadRequestException("Task deadline must not be earlier than start date");
        }
    }

    private User loadUser(String userId) {
        return users.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found"));
    }

    private User loadAssigneeMember(String memberId) {
        User member = users.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("Member user not found"));
        if (member.getRole() != Role.MEMBER) {
            throw new BadRequestException("Tasks can only be assigned to users with MEMBER role");
        }
        return member;
    }

    private void requireRole(User user, Role required, String message) {
        if (user.getRole() != required) {
            throw new ForbiddenException(message);
        }
    }
}
