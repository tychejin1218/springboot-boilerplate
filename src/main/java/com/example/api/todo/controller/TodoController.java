package com.example.api.todo.controller;

import com.example.api.common.component.RedisComponent;
import com.example.api.common.constants.Constants;
import com.example.api.common.dto.CustomUser;
import com.example.api.common.response.BaseResponse;
import com.example.api.common.response.PageResponse;
import com.example.api.todo.dto.TodoDto;
import com.example.api.todo.service.TodoService;
import java.util.List;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.core.type.TypeReference;

/**
 * 할 일 컨트롤러
 */
@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/todos")
public class TodoController implements TodoControllerDocs {

  private static final String LIST_CACHE_KEY = Constants.BP_CACHE_PREFIX + "todos:list";
  private static final String CACHE_PREFIX = Constants.BP_CACHE_PREFIX + "todo:";

  private final TodoService todoService;
  private final RedisComponent redisComponent;

  @Override
  @GetMapping
  public BaseResponse<List<TodoDto.Response>> getTodoList(
      @AuthenticationPrincipal CustomUser user,
      @RequestParam(value = "title", required = false) String title,
      @RequestParam(value = "completed", required = false) Boolean completed) {
    return BaseResponse.ok(todoService.getTodoList(TodoDto.Request.builder()
        .memberId(user.getMember().getId())
        .title(title)
        .completed(completed)
        .build()));
  }

  @Override
  @GetMapping("/paged")
  public BaseResponse<PageResponse<TodoDto.Response>> getPagedTodoList(
      @AuthenticationPrincipal CustomUser user,
      @RequestParam(value = "title", required = false) String title,
      @RequestParam(value = "description", required = false) String description,
      @RequestParam(value = "completed", required = false) Boolean completed,
      @RequestParam(value = "page", required = false, defaultValue = "0") int page,
      @RequestParam(value = "size", required = false, defaultValue = "10") int size,
      @RequestParam(value = "sorts", required = false) List<String> sorts) {
    TodoDto.PageRequest pageRequest =
        TodoDto.PageRequest.of(title, description, completed, page, size, sorts);
    pageRequest.setMemberId(user.getMember().getId());
    Page<TodoDto.Response> paged = todoService.getPagedTodoList(pageRequest);
    return BaseResponse.ok(PageResponse.of(
        paged.getContent(), paged.getTotalElements(), paged.getNumber(), paged.getSize()));
  }

  @Override
  @GetMapping("/{id}")
  public BaseResponse<TodoDto.Response> getTodo(
      @AuthenticationPrincipal CustomUser user,
      @PathVariable Long id) {
    Long memberId = user.getMember().getId();
    TodoDto.Response response = redisComponent.getCacheOrDefault(
        cacheKey(memberId, id),
        new TypeReference<>() {
        },
        () -> todoService.getTodo(memberId, id),
        10, TimeUnit.MINUTES);
    return BaseResponse.ok(response);
  }

  @Override
  @PostMapping
  public BaseResponse<TodoDto.Response> insertTodo(
      @AuthenticationPrincipal CustomUser user,
      @RequestBody TodoDto.InsertRequest request) {
    redisComponent.deleteKey(LIST_CACHE_KEY);
    // 요청 본문의 memberId 는 쓰지 않고 로그인 회원으로 등록한다
    return BaseResponse.ok(todoService.insertTodo(TodoDto.InsertRequest.builder()
        .memberId(user.getMember().getId())
        .title(request.getTitle())
        .description(request.getDescription())
        .completed(request.getCompleted())
        .build()));
  }

  @Override
  @PutMapping("/{id}")
  public BaseResponse<TodoDto.Response> updateTodo(
      @AuthenticationPrincipal CustomUser user,
      @PathVariable Long id,
      @RequestBody TodoDto.UpdateRequest request) {
    Long memberId = user.getMember().getId();
    TodoDto.Response response = todoService.updateTodo(memberId, id, request);
    evictCache(memberId, id);
    return BaseResponse.ok(response);
  }

  @Override
  @DeleteMapping("/{id}")
  public BaseResponse<TodoDto.Response> deleteTodo(
      @AuthenticationPrincipal CustomUser user,
      @PathVariable Long id) {
    Long memberId = user.getMember().getId();
    TodoDto.Response response = todoService.deleteTodo(memberId, id);
    evictCache(memberId, id);
    return BaseResponse.ok(response);
  }

  private void evictCache(Long memberId, Long id) {
    redisComponent.deleteKey(cacheKey(memberId, id));
    redisComponent.deleteKey(LIST_CACHE_KEY);
  }

  /** 단건 캐시 키. 회원별로 나눠 다른 회원의 캐시가 응답으로 나가지 않게 한다 */
  private String cacheKey(Long memberId, Long id) {
    return CACHE_PREFIX + memberId + ":" + id;
  }
}
