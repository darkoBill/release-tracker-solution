package com.neon.releasetracker.dto.request;

import com.neon.releasetracker.domain.enums.ReleaseStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.UUID;

public record UpdateReleaseRequest(
    @NotNull(message = "ID is required")
    UUID id,
    
    @NotBlank(message = "Name is required")
    @Size(max = 255, message = "Name must not exceed 255 characters")
    String name,
    
    @Size(max = 2000, message = "Description must not exceed 2000 characters")
    String description,
    
    @NotNull(message = "Status is required")
    ReleaseStatus status,
    
    @NotNull(message = "Release date is required")
    LocalDate releaseDate
) {}