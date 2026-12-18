package com.fsd18.taskassignment.repository;

import com.fsd18.taskassignment.model.Assignment;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface AssignmentRepository extends MongoRepository<Assignment, String> {
    List<Assignment> findAllByOrderByCreatedAtDesc();
    List<Assignment> findByMemberIdOrderByCreatedAtDesc(String memberId);
    List<Assignment> findByTaskId(String taskId);
    boolean existsByTaskIdAndMemberId(String taskId, String memberId);
}
