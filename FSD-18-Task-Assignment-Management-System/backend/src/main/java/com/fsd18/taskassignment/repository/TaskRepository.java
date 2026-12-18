package com.fsd18.taskassignment.repository;

import com.fsd18.taskassignment.model.TaskItem;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface TaskRepository extends MongoRepository<TaskItem, String> {
    List<TaskItem> findAllByOrderByCreatedAtDesc();
}
