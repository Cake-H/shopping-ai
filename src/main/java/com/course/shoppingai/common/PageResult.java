package com.course.shoppingai.common;

import java.util.List;

/**
 * 统一分页响应体。
 */
public record PageResult<T>(
        List<T> records,
        long total,
        int page,
        int size
) {
    public int pages() {
        if (size <= 0) {
            return 0;
        }
        return (int) Math.ceil((double) total / size);
    }

    public static int normalizePage(Integer page) {
        return page == null || page < 1 ? 1 : page;
    }

    public static int normalizeSize(Integer size, int defaultSize, int maxSize) {
        if (size == null || size < 1) {
            return defaultSize;
        }
        return Math.min(size, maxSize);
    }

    public static int offset(int page, int size) {
        return (page - 1) * size;
    }
}
