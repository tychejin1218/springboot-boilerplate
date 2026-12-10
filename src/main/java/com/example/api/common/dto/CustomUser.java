package com.example.api.common.dto;

import com.example.api.domain.entity.Member;
import java.io.Serial;
import java.util.Arrays;
import java.util.Collection;
import java.util.stream.Collectors;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;

/**
 * 회원 엔티티를 담은 Spring Security 사용자 정보
 */
@Getter
@Setter
@ToString
public class CustomUser extends User {

  @Serial
  private static final long serialVersionUID = 2766590282782490762L;

  private transient Member member;

  public CustomUser(Member member) {
    super(member.getName(), member.getPassword(), getAuthorities(member.getRole()));
    this.member = member;
  }

  public static Collection<GrantedAuthority> getAuthorities(String roles) {
    return Arrays.stream(roles.split(",")).toList()
        .stream()
        .map(SimpleGrantedAuthority::new)
        .collect(Collectors.toList());
  }
}
