package com.neon.releasetracker.service.impl;

import com.neon.releasetracker.domain.entity.Release;
import com.neon.releasetracker.dto.filter.ReleaseFilter;
import com.neon.releasetracker.dto.request.CreateReleaseRequest;
import com.neon.releasetracker.dto.request.UpdateReleaseRequest;
import com.neon.releasetracker.dto.response.ReleaseResponse;
import com.neon.releasetracker.exception.DuplicateReleaseNameException;
import com.neon.releasetracker.exception.IdMismatchException;
import com.neon.releasetracker.exception.ReleaseNotFoundException;
import com.neon.releasetracker.mapper.ReleaseMapper;
import com.neon.releasetracker.repository.ReleaseRepository;
import com.neon.releasetracker.repository.specification.ReleaseSpecification;
import com.neon.releasetracker.service.ReleaseService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class ReleaseServiceImpl implements ReleaseService {
    
    private final ReleaseRepository releaseRepository;
    private final ReleaseMapper releaseMapper;
    
    @Override
    @Cacheable(value = "releases", key = "#filter.toString() + '_' + #pageable.toString()")
    public Page<ReleaseResponse> findAll(ReleaseFilter filter, Pageable pageable) {
        log.debug("Finding releases with filter: {} and pageable: {}", filter, pageable);
        
        Specification<Release> specification = ReleaseSpecification.withFilter(filter);
        Page<Release> releases = releaseRepository.findAll(specification, pageable);
        
        return releases.map(releaseMapper::toResponse);
    }
    
    @Override
    @Cacheable(value = "release-by-id", key = "#id")
    public ReleaseResponse findById(UUID id) {
        log.debug("Finding release by id: {}", id);
        
        Release release = releaseRepository.findById(id)
            .orElseThrow(() -> new ReleaseNotFoundException(id));
        
        return releaseMapper.toResponse(release);
    }
    
    @Override
    @Transactional
    @CacheEvict(value = {"releases", "release-count"}, allEntries = true)
    @PreAuthorize("hasRole('USER')")
    public ReleaseResponse create(CreateReleaseRequest request) {
        log.debug("Creating release with name: {}", request.name());
        
        validateUniqueReleaseName(request.name());
        
        Release release = releaseMapper.toEntity(request);
        Release savedRelease = releaseRepository.save(release);
        
        log.info("Created release with id: {} and name: {}", savedRelease.getId(), savedRelease.getName());
        return releaseMapper.toResponse(savedRelease);
    }
    
    @Override
    @Transactional
    @CacheEvict(value = {"releases", "release-by-id", "release-count"}, allEntries = true)
    @PreAuthorize("hasRole('USER')")
    public ReleaseResponse update(UUID id, UpdateReleaseRequest request) {
        log.debug("Updating release with id: {}", id);
        
        if (!id.equals(request.id())) {
            throw new IdMismatchException(id, request.id());
        }
        
        Release existingRelease = releaseRepository.findById(id)
            .orElseThrow(() -> new ReleaseNotFoundException(id));
        
        if (!existingRelease.getName().equalsIgnoreCase(request.name())) {
            validateUniqueReleaseNameForUpdate(request.name(), id);
        }
        
        releaseMapper.updateEntity(existingRelease, request);
        Release updatedRelease = releaseRepository.save(existingRelease);
        
        log.info("Updated release with id: {}", updatedRelease.getId());
        return releaseMapper.toResponse(updatedRelease);
    }
    
    @Override
    @Transactional
    @CacheEvict(value = {"releases", "release-by-id", "release-count"}, allEntries = true)
    @PreAuthorize("hasRole('ADMIN')")
    public void deleteById(UUID id) {
        log.debug("Deleting release with id: {}", id);
        
        try {
            releaseRepository.deleteById(id);
            log.info("Deleted release with id: {}", id);
        } catch (org.springframework.dao.EmptyResultDataAccessException ignored) {
            // Idempotent: deleting a missing resource is a no-op
            log.debug("Release with id: {} not found, treating as idempotent delete", id);
        }
    }
    
    private void validateUniqueReleaseName(String name) {
        releaseRepository.findByNameIgnoreCase(name)
            .ifPresent(existing -> {
                throw new DuplicateReleaseNameException(name);
            });
    }
    
    private void validateUniqueReleaseNameForUpdate(String name, UUID excludeId) {
        if (releaseRepository.existsByNameIgnoreCaseAndIdNot(name, excludeId)) {
            throw new DuplicateReleaseNameException(name);
        }
    }
}