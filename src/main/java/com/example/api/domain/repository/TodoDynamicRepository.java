package com.example.api.domain.repository;

import com.example.api.domain.entity.TodoDynamic;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * {@link TodoDynamic} 리포지토리
 */
public interface TodoDynamicRepository extends
    JpaRepository<TodoDynamic, Long> {

}
