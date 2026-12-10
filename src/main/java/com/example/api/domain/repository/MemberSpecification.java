package com.example.api.domain.repository;

import com.example.api.domain.entity.Member;
import org.springframework.data.jpa.domain.Specification;

/**
 * 회원 검색 조건 Specification
 */
public class MemberSpecification {

  public static Specification<Member> likeName(String name) {
    return (root, query, criteriaBuilder)
        -> criteriaBuilder.like(root.get("name"), "%" + name + "%");
  }

  public static Specification<Member> likeEmail(String email) {
    return (root, query, criteriaBuilder)
        -> criteriaBuilder.like(root.get("email"), "%" + email + "%");
  }
}
