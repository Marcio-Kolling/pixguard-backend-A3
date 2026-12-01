package com.pixguard.backend.service;
import org.springframework.data.domain.*;
public final class Pagination {
    private Pagination() {}
    public static Pageable of(int page, int size, String... fields) {
        if (page < 0 || size < 1 || size > 100) throw ApiException.invalid("Use page >= 0 e size entre 1 e 100.");
        return PageRequest.of(page,size,Sort.by(fields));
    }
}
