package com.fsd18.taskassignment.model;

import com.fsd18.taskassignment.model.enums.ProgressStatus;
import java.time.Instant;
import java.time.LocalDate;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "assignments")
@CompoundIndex(name = "task_member_unique_idx", def = "{'taskId': 1, 'memberId': 1}", unique = true)
public class Assignment {
    @Id
    private String id;

    @Indexed
    private String taskId;

    @Indexed
    private String memberId;

    private String assignedBy;
    private LocalDate assignmentDate;
    private ProgressStatus progressStatus;
    private String progressNote;

    private Instant createdAt;
    private Instant updatedAt;
}
