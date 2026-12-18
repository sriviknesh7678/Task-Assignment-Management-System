package com.fsd18.taskassignment.model;

import com.fsd18.taskassignment.model.enums.TaskStatus;
import java.time.Instant;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "tasks")
public class TaskItem {
    @Id
    private String id;

    private String title;
    private String description;
    private LocalDate startDate;
    private LocalDate deadline;

    @Indexed
    private TaskStatus status;

    @Indexed
    private String createdBy;

    private Instant createdAt;
    private Instant updatedAt;
}
