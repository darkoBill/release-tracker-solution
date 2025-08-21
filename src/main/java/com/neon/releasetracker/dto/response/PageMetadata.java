package com.neon.releasetracker.dto.response;

public record PageMetadata(
    int page,
    int size,
    long total,
    int totalPages
) {}