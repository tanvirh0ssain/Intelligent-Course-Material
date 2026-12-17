package com.courseqa.common;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;

public final class PageUtils {

    public static final int DEFAULT_PAGE_SIZE = 10;
    public static final int MAX_PAGE_SIZE = 50;

    private PageUtils() {
    }

    public static Pageable pageable(int page, int size, Sort sort) {
        return PageRequest.of(validPage(page), validSize(size), sort);
    }

    public static int validPage(int page) {
        if (page < 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "page must be greater than or equal to 0");
        }
        return page;
    }

    public static int validSize(int size) {
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "VALIDATION_ERROR", "size must be between 1 and " + MAX_PAGE_SIZE);
        }
        return size;
    }
}
