package com.example.api.domain.repository;

import com.example.api.domain.entity.Todo;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * 할 일 리포지토리
 */
public interface TodoRepository extends JpaRepository<Todo, Long> {
}
