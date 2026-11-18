package org.aibles.intellihirequestion.dto.response;

import java.util.List;
import java.util.function.Function;
import lombok.Builder;
import lombok.Data;
import org.springframework.data.domain.Page;

@Data
@Builder
public class PageResponse<T> {

    private List<T> content;
    private int page;
    private int size;
    private long totalElements;
    private int totalPages;

    /** Maps the page content in one call, so mappers can batch-load related rows (e.g. tags). */
    public static <E, T> PageResponse<T> from(Page<E> page, Function<List<E>, List<T>> mapper) {
        return PageResponse.<T>builder()
                .content(mapper.apply(page.getContent()))
                .page(page.getNumber())
                .size(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .build();
    }
}
