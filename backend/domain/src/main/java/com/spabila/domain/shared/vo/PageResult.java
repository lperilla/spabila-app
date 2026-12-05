package com.spabila.domain.shared.vo;

import java.util.List;

/** Una página de resultados: los elementos de la página (0-based) y el total de elementos que cumplen la consulta. */
public record PageResult<T>(List<T> items, int page, int size, long total) {

    public PageResult {
        items = List.copyOf(items);
    }

    /** Misma página con los elementos transformados. */
    public <R> PageResult<R> map(java.util.function.Function<? super T, ? extends R> mapper) {
        return new PageResult<>(items.stream().<R>map(mapper).toList(), page, size, total);
    }
}
