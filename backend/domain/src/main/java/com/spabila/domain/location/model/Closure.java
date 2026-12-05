package com.spabila.domain.location.model;

import com.spabila.domain.shared.vo.TimeInterval;

/** Cierre excepcional (festivo, obras...) de todo el lugar durante un intervalo. */
public record Closure(Long id, long locationId, TimeInterval interval, String reason) {
}
