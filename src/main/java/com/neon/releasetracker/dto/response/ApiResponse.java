package com.neon.releasetracker.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiResponse<T>(
    T data,
    PageMetadata meta
) {
    public static <T> ApiResponse<T> of(T data) {
        return new ApiResponse<>(data, null);
    }
    
    public static <T> ApiResponse<T> of(T data, PageMetadata meta) {
        return new ApiResponse<>(data, meta);
    }
}