package com.fsd18.taskassignment.repository;

import com.fsd18.taskassignment.model.User;
import com.fsd18.taskassignment.model.enums.Role;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface UserRepository extends MongoRepository<User, String> {
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    List<User> findByRoleOrderByNameAsc(Role role);
}
