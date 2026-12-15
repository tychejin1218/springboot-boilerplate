package com.example.api.todo.service;

import com.example.api.common.exception.ApiException;
import com.example.api.common.type.ApiStatus;
import com.example.api.domain.entity.Member;
import com.example.api.domain.entity.Todo;
import com.example.api.domain.entity.TodoDynamic;
import com.example.api.domain.repository.MemberRepository;
import com.example.api.domain.repository.TodoDynamicRepository;
import com.example.api.domain.repository.TodoRepository;
import com.example.api.todo.dto.TodoDto;
import com.example.api.todo.repository.TodoQueryRepository;
import java.util.List;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 할 일 서비스
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class TodoService {

  private final TodoRepository todoRepository;
  private final TodoQueryRepository todoQueryRepository;
  private final TodoDynamicRepository todoDynamicRepository;
  private final MemberRepository memberRepository;

  /**
   * 할 일 목록 조회
   *
   * @param todoRequest 검색 조건
   * @return 할 일 목록
   */
  @Transactional(readOnly = true)
  public List<TodoDto.Response> getTodoList(TodoDto.Request todoRequest) {
    return todoQueryRepository.selectTodoList(todoRequest);
  }

  /**
   * 페이징 적용된 할 일 목록 조회
   *
   * @param pageRequest 검색 및 페이징 조건
   * @return 할 일 목록
   */
  @Transactional(readOnly = true)
  public Page<TodoDto.Response> getPagedTodoList(TodoDto.PageRequest pageRequest) {
    return todoQueryRepository.selectPagedTodoList(pageRequest);
  }

  /**
   * 특정 할 일 조회 (등록한 회원만 가능)
   *
   * @param memberId 로그인 회원 아이디
   * @param id       할 일 아이디
   * @return 할 일 상세 정보
   */
  @Transactional(readOnly = true)
  public TodoDto.Response getTodo(Long memberId, Long id) {
    return toResponse(getOwnedTodoEntity(memberId, id));
  }

  /**
   * 할 일 추가
   *
   * @param insertTodoRequest 추가할 할 일 정보
   * @return 추가된 할 일 정보
   */
  @Transactional
  public TodoDto.Response insertTodo(TodoDto.InsertRequest insertTodoRequest) {

    Member memberEntity = memberRepository.findById(insertTodoRequest.getMemberId())
        .orElseThrow(() -> new ApiException(ApiStatus.MEMBER_NOT_FOUND));

    Todo savedEntity = todoRepository.save(Todo.builder()
        .memberId(memberEntity.getId())
        .title(insertTodoRequest.getTitle())
        .description(insertTodoRequest.getDescription())
        // 요청에 completed 가 없으면 미완료로 등록한다 (컬럼이 NOT NULL)
        .completed(Boolean.TRUE.equals(insertTodoRequest.getCompleted()))
        .build());

    return TodoDto.Response.from(savedEntity, memberEntity);
  }

  /**
   * 할 일 수정 (등록한 회원만 가능)
   *
   * @param memberId          로그인 회원 아이디
   * @param id                수정할 할 일 아이디
   * @param updateTodoRequest 수정할 할 일 정보
   * @return 수정된 할 일 정보
   */
  @Transactional
  public TodoDto.Response updateTodo(
      Long memberId, Long id, TodoDto.UpdateRequest updateTodoRequest) {

    Todo todoEntity = getOwnedTodoEntity(memberId, id);

    if (StringUtils.hasText(updateTodoRequest.getTitle())) {
      todoEntity.setTitle(updateTodoRequest.getTitle());
    }

    if (StringUtils.hasText(updateTodoRequest.getDescription())) {
      todoEntity.setDescription(updateTodoRequest.getDescription());
    }

    if (updateTodoRequest.getCompleted() != null) {
      todoEntity.setCompleted(updateTodoRequest.getCompleted());
    }

    return toResponse(todoRepository.save(todoEntity));
  }

  /**
   * 할 일 삭제 (등록한 회원만 가능)
   *
   * @param memberId 로그인 회원 아이디
   * @param id       삭제할 할 일의 아이디
   * @return 삭제된 할 일 정보
   */
  @Transactional
  public TodoDto.Response deleteTodo(Long memberId, Long id) {
    Todo todoEntity = getOwnedTodoEntity(memberId, id);
    todoRepository.delete(todoEntity);
    return toResponse(todoEntity);
  }

  /**
   * 할 일 완료 상태 변경
   *
   * @param dynamicRequest 변경할 할 일 정보
   */
  @Transactional
  public void updateTodoCompleted(TodoDto.DynamicRequest dynamicRequest) {

    TodoDynamic todoDynamic = todoDynamicRepository.findById(dynamicRequest.getId())
        .orElseThrow(() -> new ApiException(ApiStatus.TODO_NOT_FOUND));

    todoDynamic.updateCompleted(dynamicRequest.getCompleted());
    todoDynamicRepository.save(todoDynamic);
  }

  /**
   * 할 일 엔티티 조회
   *
   * @param todoId 할 일 아이디
   * @return 할 일 엔티티
   */
  private Todo getTodoEntity(Long todoId) {
    return todoRepository.findById(todoId)
        .orElseThrow(() -> new ApiException(ApiStatus.TODO_NOT_FOUND));
  }

  /**
   * 로그인 회원이 등록한 할 일 엔티티 조회
   *
   * <p>할 일이 없으면 TODO_NOT_FOUND, 등록한 회원이 아니면 PERMISSION_FORBIDDEN
   *
   * @param memberId 로그인 회원 아이디
   * @param todoId   할 일 아이디
   * @return 할 일 엔티티
   */
  private Todo getOwnedTodoEntity(Long memberId, Long todoId) {
    Todo todoEntity = getTodoEntity(todoId);
    if (!Objects.equals(todoEntity.getMemberId(), memberId)) {
      throw new ApiException(ApiStatus.PERMISSION_FORBIDDEN);
    }
    return todoEntity;
  }

  /**
   * 할 일 엔티티를 회원 정보가 포함된 응답 DTO 로 변환
   *
   * @param todoEntity 할 일 엔티티
   * @return 할 일 정보
   */
  private TodoDto.Response toResponse(Todo todoEntity) {
    Member member = todoEntity.getMemberId() == null ? null
        : memberRepository.findById(todoEntity.getMemberId()).orElse(null);
    return TodoDto.Response.from(todoEntity, member);
  }
}
