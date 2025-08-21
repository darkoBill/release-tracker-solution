package com.neon.releasetracker.controller;

import com.neon.releasetracker.dto.filter.ReleaseFilter;
import com.neon.releasetracker.dto.request.CreateReleaseRequest;
import com.neon.releasetracker.dto.request.UpdateReleaseRequest;
import com.neon.releasetracker.dto.response.ApiResponse;
import com.neon.releasetracker.dto.response.PageMetadata;
import com.neon.releasetracker.dto.response.ReleaseResponse;
import com.neon.releasetracker.service.ReleaseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/releases")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Release Management", description = "Operations for managing software releases")
public class ReleaseController {
    
    private final ReleaseService releaseService;
    
    @GetMapping
    @Operation(summary = "Get all releases", description = "Retrieve a paginated list of releases with optional filtering")
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Successfully retrieved releases"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid filter parameters")
    })
    public ResponseEntity<ApiResponse<List<ReleaseResponse>>> getAllReleases(
            @Parameter(description = "Filter parameters") ReleaseFilter filter,
            @Parameter(description = "Pagination parameters") 
            @PageableDefault(size = 20, sort = "releaseDate", direction = Sort.Direction.DESC) Pageable pageable) {
        
        log.info("GET /api/releases - filter: {}, page: {}, size: {}", filter, pageable.getPageNumber(), pageable.getPageSize());
        
        Page<ReleaseResponse> releases = releaseService.findAll(filter, pageable);
        
        PageMetadata metadata = new PageMetadata(
            releases.getNumber(),
            releases.getSize(),
            releases.getTotalElements(),
            releases.getTotalPages()
        );
        
        return ResponseEntity.ok(ApiResponse.of(releases.getContent(), metadata));
    }
    
    @GetMapping("/{id}")
    @Operation(summary = "Get release by ID", description = "Retrieve a single release by its unique identifier")
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Release found"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Release not found")
    })
    public ResponseEntity<ApiResponse<ReleaseResponse>> getReleaseById(
            @Parameter(description = "Release ID", required = true) @PathVariable UUID id) {
        
        log.info("GET /api/releases/{}", id);
        
        ReleaseResponse release = releaseService.findById(id);
        return ResponseEntity.ok(ApiResponse.of(release));
    }
    
    @PostMapping
    @Operation(summary = "Create a new release", description = "Create a new release with the provided details")
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "201", description = "Release created successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid input data"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Release with same name already exists")
    })
    public ResponseEntity<ApiResponse<ReleaseResponse>> createRelease(
            @Parameter(description = "Release creation request", required = true) 
            @Valid @RequestBody CreateReleaseRequest request) {
        
        log.info("POST /api/releases - name: {}", request.name());
        
        ReleaseResponse createdRelease = releaseService.create(request);
        
        URI location = ServletUriComponentsBuilder
            .fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(createdRelease.id())
            .toUri();
        
        return ResponseEntity
            .created(location)
            .body(ApiResponse.of(createdRelease));
    }
    
    @PutMapping("/{id}")
    @Operation(summary = "Update an existing release", description = "Update a release with the provided details")
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "200", description = "Release updated successfully"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "400", description = "Invalid input data or ID mismatch"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "404", description = "Release not found"),
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "409", description = "Another release with same name already exists")
    })
    public ResponseEntity<ApiResponse<ReleaseResponse>> updateRelease(
            @Parameter(description = "Release ID", required = true) @PathVariable UUID id,
            @Parameter(description = "Release update request", required = true) 
            @Valid @RequestBody UpdateReleaseRequest request) {
        
        log.info("PUT /api/releases/{}", id);
        
        ReleaseResponse updatedRelease = releaseService.update(id, request);
        return ResponseEntity.ok(ApiResponse.of(updatedRelease));
    }
    
    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a release", description = "Delete a release by its unique identifier")
    @ApiResponses(value = {
        @io.swagger.v3.oas.annotations.responses.ApiResponse(responseCode = "204", description = "Release deleted successfully or already deleted")
    })
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public ResponseEntity<Void> deleteRelease(
            @Parameter(description = "Release ID", required = true) @PathVariable UUID id) {
        
        log.info("DELETE /api/releases/{}", id);
        
        releaseService.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}