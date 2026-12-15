package com.example.api.todo.controller;

import com.example.api.common.dto.CustomUser;
import com.example.api.common.response.BaseResponse;
import com.example.api.common.response.PageResponse;
import com.example.api.todo.dto.TodoDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;

/**
 * 할 일 API 문서 (Swagger)
 */
@Tag(name = "할 일 API", description = "할 일 조회·추가·수정·삭제")
public interface TodoControllerDocs {

  /**
   * 할 일 목록 조회
   *
   * @param user 로그인 회원
   * @return 할 일 목록
   */
  @Operation(summary = "할 일 목록 조회", description = "로그인 회원의 할 일 중 검색 조건에 맞는 할 일 목록을 아이디 내림차순으로 조회한다.")
  BaseResponse<List<TodoDto.Response>> getTodoList(
      @Parameter(hidden = true) CustomUser user,
      String title,
      Boolean completed);

  /**
   * 페이징 처리된 할 일 목록 조회
   *
   * @param user 로그인 회원
   * @return 페이징 처리된 할 일 목록
   */
  @Operation(summary = "할 일 목록 조회 (페이징)", description = "로그인 회원의 할 일만 조회한다. page 는 1부터 시작하며, 0 또는 생략하면 첫 페이지다.")
  @Parameter(name = "sorts", description = "정렬 조건 (필드명,방향)", example = "id,desc")
  BaseResponse<PageResponse<TodoDto.Response>> getPagedTodoList(
      @Parameter(hidden = true) CustomUser user,
      String title,
      String description,
      Boolean completed,
      int page,
      int size,
      List<String> sorts);

  /**
   * 할 일 단건 조회
   *
   * @param user 로그인 회원
   * @param id   할 일 아이디
   * @return 할 일 정보
   */
  @Operation(summary = "할 일 단건 조회", description = "등록한 회원만 조회할 수 있다.")
  @Parameter(name = "id", description = "할 일 아이디", example = "1")
  BaseResponse<TodoDto.Response> getTodo(@Parameter(hidden = true) CustomUser user, Long id);

  /**
   * 할 일 추가
   *
   * @param user    로그인 회원
   * @param request 추가할 할 일 정보
   * @return 추가된 할 일 정보
   */
  @Operation(summary = "할 일 추가", description = "로그인 회원의 할 일로 등록한다.")
  BaseResponse<TodoDto.Response> insertTodo(
      @Parameter(hidden = true) CustomUser user, TodoDto.InsertRequest request);

  /**
   * 할 일 수정
   *
   * @param user    로그인 회원
   * @param id      수정할 할 일 아이디
   * @param request 수정할 할 일 정보
   * @return 수정된 할 일 정보
   */
  @Operation(summary = "할 일 수정", description = "값이 있는 필드만 수정한다. 등록한 회원만 수정할 수 있다.")
  @Parameter(name = "id", description = "할 일 아이디", example = "1")
  BaseResponse<TodoDto.Response> updateTodo(
      @Parameter(hidden = true) CustomUser user, Long id, TodoDto.UpdateRequest request);

  /**
   * 할 일 삭제
   *
   * @param user 로그인 회원
   * @param id   삭제할 할 일 아이디
   * @return 삭제된 할 일 정보
   */
  @Operation(summary = "할 일 삭제", description = "등록한 회원만 삭제할 수 있다.")
  @Parameter(name = "id", description = "할 일 아이디", example = "1")
  BaseResponse<TodoDto.Response> deleteTodo(@Parameter(hidden = true) CustomUser user, Long id);
}
