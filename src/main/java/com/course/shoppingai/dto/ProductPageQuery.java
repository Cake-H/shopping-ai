package com.course.shoppingai.dto;

public record ProductPageQuery(
        Integer page,
        Integer size,
        String keyword,
        String category,
        String sort
) {
    public static final String SORT_NEWEST = "newest";
    public static final String SORT_REVENUE = "revenue";
}
