package com.example.api.member.controller;

import com.example.api.common.component.RedisComponent;
import com.example.api.common.constants.Constants;
import com.example.api.common.response.BaseResponse;
import com.example.api.common.response.PageResponse;
import com.example.api.member.dto.MemberDto;
import com.example.api.member.service.MemberService;
import java.util.List;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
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
 * 회원 컨트롤러
 */
@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/members")
public class MemberController implements MemberControllerDocs {

  private static final String LIST_CACHE_KEY = Constants.BP_CACHE_PREFIX + "members:list";
  private static final String CACHE_PREFIX = Constants.BP_CACHE_PREFIX + "member:";

  private final MemberService memberService;
  private final RedisComponent redisComponent;

  @Override
  @GetMapping
  public BaseResponse<List<MemberDto.Response>> getMemberList(
      @RequestParam(value = "email", required = false) String email,
      @RequestParam(value = "name", required = false) String name) {
    return BaseResponse.ok(memberService.getMemberList(MemberDto.Request.of(email, name)));
  }

  @Override
  @GetMapping("/paged")
  public BaseResponse<PageResponse<MemberDto.Response>> getPagedMemberList(
      @RequestParam(value = "email", required = false) String email,
      @RequestParam(value = "name", required = false) String name,
      @RequestParam(value = "page", required = false, defaultValue = "0") int page,
      @RequestParam(value = "size", required = false, defaultValue = "10") int size,
      @RequestParam(value = "sorts", required = false) List<String> sorts) {
    Page<MemberDto.Response> paged = memberService.getPagedMemberList(
        MemberDto.PageRequest.of(email, name, page, size, sorts));
    return BaseResponse.ok(PageResponse.of(
        paged.getContent(), paged.getTotalElements(), paged.getNumber(), paged.getSize()));
  }

  @Override
  @GetMapping("/{id}")
  public BaseResponse<MemberDto.Response> getMember(@PathVariable Long id) {
    MemberDto.Response response = redisComponent.getCacheOrDefault(
        CACHE_PREFIX + id,
        new TypeReference<>() {
        },
        () -> memberService.getMember(id),
        10, TimeUnit.MINUTES);
    return BaseResponse.ok(response);
  }

  @Override
  @PostMapping
  public BaseResponse<MemberDto.Response> insertMember(
      @RequestBody MemberDto.InsertRequest request) {
    redisComponent.deleteKey(LIST_CACHE_KEY);
    return BaseResponse.ok(memberService.insertMember(request));
  }

  @Override
  @PutMapping("/{id}")
  public BaseResponse<MemberDto.Response> updateMember(
      @PathVariable Long id,
      @RequestBody MemberDto.UpdateRequest request) {
    MemberDto.Response response = memberService.updateMember(id, request);
    evictCache(id);
    return BaseResponse.ok(response);
  }

  @Override
  @DeleteMapping("/{id}")
  public BaseResponse<MemberDto.Response> deleteMember(@PathVariable Long id) {
    MemberDto.Response response = memberService.deleteMember(id);
    evictCache(id);
    return BaseResponse.ok(response);
  }

  private void evictCache(Long id) {
    redisComponent.deleteKey(CACHE_PREFIX + id);
    redisComponent.deleteKey(LIST_CACHE_KEY);
  }
}
