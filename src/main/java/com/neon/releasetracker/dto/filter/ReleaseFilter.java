package com.neon.releasetracker.dto.filter;

import com.neon.releasetracker.domain.enums.ReleaseStatus;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public record ReleaseFilter(
    ReleaseStatus status,
    
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    LocalDate fromDate,
    
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    LocalDate toDate,
    
    String q
) {}