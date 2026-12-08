package com.industrialerp.masters.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

final class Paging {

    private Paging() {
    }

    static Pageable of(int page, int size, Sort sort) {
        return PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100), sort);
    }

    static Pageable of(int page, int size) {
        return of(page, size, Sort.unsorted());
    }

    static String term(String q) {
        return q == null ? "" : q.strip();
    }
}
