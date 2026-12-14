package com.example.api.member.controller;

import com.example.api.common.response.BaseResponse;
import com.example.api.common.response.PageResponse;
import com.example.api.member.dto.MemberDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;

/**
 * 회원 API 문서 (Swagger)
 */
@Tag(name = "회원 API", description = "회원 조회·추가·수정·삭제")
public interface MemberControllerDocs {

  /**
   * 회원 목록 조회
   *
   * @return 회원 목록
   */
  @Operation(summary = "회원 목록 조회", description = "검색 조건에 맞는 회원 목록을 아이디 내림차순으로 조회한다.")
  BaseResponse<List<MemberDto.Response>> getMemberList(
      String email,
      String name);

  /**
   * 페이징 처리된 회원 목록 조회
   *
   * @return 페이징 처리된 회원 목록
   */
  @Operation(summary = "회원 목록 조회 (페이징)", description = "page 는 1부터 시작하며, 0 또는 생략하면 첫 페이지다.")
  @Parameter(name = "sorts", description = "정렬 조건 (필드명,방향)", example = "id,desc")
  BaseResponse<PageResponse<MemberDto.Response>> getPagedMemberList(
      String email,
      String name,
      int page,
      int size,
      List<String> sorts);

  /**
   * 회원 단건 조회
   *
   * @param id 회원 아이디
   * @return 회원 정보
   */
  @Operation(summary = "회원 단건 조회")
  @Parameter(name = "id", description = "회원 아이디", example = "1")
  BaseResponse<MemberDto.Response> getMember(Long id);

  /**
   * 회원 추가
   *
   * @param request 추가할 회원 정보
   * @return 추가된 회원 정보
   */
  @Operation(summary = "회원 추가")
  BaseResponse<MemberDto.Response> insertMember(MemberDto.InsertRequest request);

  /**
   * 회원 수정
   *
   * @param id      수정할 회원 아이디
   * @param request 수정할 회원 정보
   * @return 수정된 회원 정보
   */
  @Operation(summary = "회원 수정", description = "값이 있는 필드만 수정한다.")
  @Parameter(name = "id", description = "회원 아이디", example = "1")
  BaseResponse<MemberDto.Response> updateMember(Long id, MemberDto.UpdateRequest request);

  /**
   * 회원 삭제
   *
   * @param id 삭제할 회원 아이디
   * @return 삭제된 회원 정보
   */
  @Operation(summary = "회원 삭제")
  @Parameter(name = "id", description = "회원 아이디", example = "1")
  BaseResponse<MemberDto.Response> deleteMember(Long id);
}
