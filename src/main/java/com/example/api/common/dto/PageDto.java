package com.example.api.common.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.ToString;
import lombok.experimental.SuperBuilder;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

/**
 * 페이징·정렬 요청 공통 DTO
 *
 * <p>page 는 1부터 시작하며, 0 이하이면 첫 페이지로 처리한다.
 */
@Schema(description = "페이징 처리 요청 DTO")
@Getter
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@ToString
public class PageDto {

  private static final int DEFAULT_PAGE = 1;
  private static final int DEFAULT_SIZE = 10;
  private static final int MAX_SIZE = 100;
  private static final int EXPECTED_SORT_PARTS = 2;

  @Schema(description = "한 페이지에 포함될 데이터 개수", example = "10", minimum = "1", maximum = "100")
  private int size;

  @Schema(description = "조회할 페이지 번호 (1부터 시작)", example = "1", minimum = "1", defaultValue = "1")
  private int page;

  @Schema(
      description = "정렬 조건 리스트. 필드명과 정렬 방향으로 구성됨. (예: 'title,desc', 'id,asc')",
      example = "[\"title,desc\", \"id,asc\"]")
  private List<String> sorts;

  public void setPage(Integer page) {
    this.page = (page == null || page <= 0) ? DEFAULT_PAGE : page;
  }

  public void setSize(Integer size) {
    this.size = (size == null || size <= 0 || size > MAX_SIZE) ? DEFAULT_SIZE : size;
  }

  public void setSorts(List<String> sorts) {
    this.sorts = sorts;
  }

  public PageRequest pageRequest() {
    setPage(this.page); // 기본값 설정
    setSize(this.size); // 기본값 설정

    if (sorts == null || sorts.isEmpty()) {
      return PageRequest.of(page - 1, size);
    }
    return PageRequest.of(page - 1, size, Sort.by(parseSortOrders(sorts)));
  }

  private List<Sort.Order> parseSortOrders(List<String> sorts) {
    return normalizeSorts(sorts).stream()
        .map(sortStr -> {
          String[] parts = sortStr.split(",");
          if (parts.length != EXPECTED_SORT_PARTS) {
            throw new IllegalArgumentException("Invalid sort parameter: " + sortStr);
          }
          String property = parts[0];
          String direction = parts[1].toUpperCase(Locale.ROOT);
          Sort.Direction sortDirection = Sort.Direction.fromOptionalString(direction)
              .orElseThrow(
                  () -> new IllegalArgumentException("Invalid sort direction: " + direction));
          return new Sort.Order(sortDirection, property);
        })
        .collect(Collectors.toList());
  }

  /**
   * 정렬 조건 정규화
   *
   * <p>쿼리 파라미터가 {@code sorts=title,desc} 하나뿐이면 스프링이 쉼표로 나눠
   * {@code ["title", "desc"]} 로 바인딩하므로, 이 경우 두 개씩 묶어 {@code "title,desc"} 로 되돌림
   *
   * @param sorts 정렬 조건 리스트
   * @return "필드명,방향" 형식의 정렬 조건 리스트
   */
  private List<String> normalizeSorts(List<String> sorts) {
    List<String> values = sorts.stream().filter(Objects::nonNull).toList();
    boolean splitByComma = values.size() % EXPECTED_SORT_PARTS == 0
        && values.stream().noneMatch(value -> value.contains(","));
    if (!splitByComma) {
      return values;
    }
    List<String> merged = new ArrayList<>();
    for (int i = 0; i < values.size(); i += EXPECTED_SORT_PARTS) {
      merged.add(values.get(i) + "," + values.get(i + 1));
    }
    return merged;
  }
}
