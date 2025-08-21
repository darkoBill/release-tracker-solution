package com.neon.releasetracker.service;

import com.neon.releasetracker.dto.filter.ReleaseFilter;
import com.neon.releasetracker.dto.request.CreateReleaseRequest;
import com.neon.releasetracker.dto.request.UpdateReleaseRequest;
import com.neon.releasetracker.dto.response.ReleaseResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface ReleaseService {
    
    Page<ReleaseResponse> findAll(ReleaseFilter filter, Pageable pageable);
    
    ReleaseResponse findById(UUID id);
    
    ReleaseResponse create(CreateReleaseRequest request);
    
    ReleaseResponse update(UUID id, UpdateReleaseRequest request);
    
    void deleteById(UUID id);
}