package com.neon.releasetracker.unit.service;

import com.neon.releasetracker.domain.entity.Release;
import com.neon.releasetracker.domain.enums.ReleaseStatus;
import com.neon.releasetracker.dto.filter.ReleaseFilter;
import com.neon.releasetracker.dto.request.CreateReleaseRequest;
import com.neon.releasetracker.dto.request.UpdateReleaseRequest;
import com.neon.releasetracker.dto.response.ReleaseResponse;
import com.neon.releasetracker.exception.DuplicateReleaseNameException;
import com.neon.releasetracker.exception.IdMismatchException;
import com.neon.releasetracker.exception.ReleaseNotFoundException;
import com.neon.releasetracker.mapper.ReleaseMapper;
import com.neon.releasetracker.repository.ReleaseRepository;
import com.neon.releasetracker.service.impl.ReleaseServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReleaseServiceImplTest {
    
    @Mock
    private ReleaseRepository releaseRepository;
    
    @Mock
    private ReleaseMapper releaseMapper;
    
    @InjectMocks
    private ReleaseServiceImpl releaseService;
    
    private Release release;
    private ReleaseResponse releaseResponse;
    private CreateReleaseRequest createRequest;
    private UpdateReleaseRequest updateRequest;
    private UUID releaseId;
    
    @BeforeEach
    void setUp() {
        releaseId = UUID.randomUUID();
        
        release = Release.builder()
            .id(releaseId)
            .name("Release 1.0")
            .description("First release")
            .status(ReleaseStatus.CREATED)
            .releaseDate(LocalDate.now().plusDays(30))
            .createdAt(Instant.now())
            .lastUpdateAt(Instant.now())
            .build();
        
        releaseResponse = new ReleaseResponse(
            releaseId,
            "Release 1.0",
            "First release",
            ReleaseStatus.CREATED,
            LocalDate.now().plusDays(30),
            Instant.now(),
            Instant.now()
        );
        
        createRequest = new CreateReleaseRequest(
            "Release 1.0",
            "First release",
            ReleaseStatus.CREATED,
            LocalDate.now().plusDays(30)
        );
        
        updateRequest = new UpdateReleaseRequest(
            releaseId,
            "Release 1.0 Updated",
            "Updated description",
            ReleaseStatus.IN_DEVELOPMENT,
            LocalDate.now().plusDays(45)
        );
    }
    
    @Test
    @DisplayName("Should find all releases with filter and pagination")
    void findAll_WithFilterAndPagination_ReturnsPagedResults() {
        Pageable pageable = PageRequest.of(0, 10);
        Page<Release> releasePage = new PageImpl<>(List.of(release));
        ReleaseFilter filter = new ReleaseFilter(null, null, null, null);
        
        when(releaseRepository.findAll(any(Specification.class), eq(pageable))).thenReturn(releasePage);
        when(releaseMapper.toResponse(release)).thenReturn(releaseResponse);
        
        Page<ReleaseResponse> result = releaseService.findAll(filter, pageable);
        
        assertThat(result).isNotNull();
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getContent().get(0)).isEqualTo(releaseResponse);
        
        verify(releaseRepository).findAll(any(Specification.class), eq(pageable));
        verify(releaseMapper).toResponse(release);
    }
    
    @Test
    @DisplayName("Should find release by ID successfully")
    void findById_ExistingRelease_ReturnsRelease() {
        when(releaseRepository.findById(releaseId)).thenReturn(Optional.of(release));
        when(releaseMapper.toResponse(release)).thenReturn(releaseResponse);
        
        ReleaseResponse result = releaseService.findById(releaseId);
        
        assertThat(result).isNotNull();
        assertThat(result).isEqualTo(releaseResponse);
        
        verify(releaseRepository).findById(releaseId);
        verify(releaseMapper).toResponse(release);
    }
    
    @Test
    @DisplayName("Should throw exception when release not found by ID")
    void findById_NonExistingRelease_ThrowsException() {
        when(releaseRepository.findById(releaseId)).thenReturn(Optional.empty());
        
        assertThatThrownBy(() -> releaseService.findById(releaseId))
            .isInstanceOf(ReleaseNotFoundException.class)
            .hasMessageContaining(releaseId.toString());
        
        verify(releaseRepository).findById(releaseId);
        verifyNoInteractions(releaseMapper);
    }
    
    @Test
    @DisplayName("Should create release successfully")
    void create_ValidRequest_ReturnsCreatedRelease() {
        when(releaseRepository.findByNameIgnoreCase(createRequest.name())).thenReturn(Optional.empty());
        when(releaseMapper.toEntity(createRequest)).thenReturn(release);
        when(releaseRepository.save(release)).thenReturn(release);
        when(releaseMapper.toResponse(release)).thenReturn(releaseResponse);
        
        ReleaseResponse result = releaseService.create(createRequest);
        
        assertThat(result).isNotNull();
        assertThat(result).isEqualTo(releaseResponse);
        
        verify(releaseRepository).findByNameIgnoreCase(createRequest.name());
        verify(releaseMapper).toEntity(createRequest);
        verify(releaseRepository).save(release);
        verify(releaseMapper).toResponse(release);
    }
    
    @Test
    @DisplayName("Should throw exception when creating release with duplicate name")
    void create_DuplicateName_ThrowsException() {
        when(releaseRepository.findByNameIgnoreCase(createRequest.name())).thenReturn(Optional.of(release));
        
        assertThatThrownBy(() -> releaseService.create(createRequest))
            .isInstanceOf(DuplicateReleaseNameException.class)
            .hasMessageContaining(createRequest.name());
        
        verify(releaseRepository).findByNameIgnoreCase(createRequest.name());
        verifyNoMoreInteractions(releaseRepository);
        verifyNoInteractions(releaseMapper);
    }
    
    @Test
    @DisplayName("Should update release successfully")
    void update_ValidRequest_ReturnsUpdatedRelease() {
        when(releaseRepository.findById(releaseId)).thenReturn(Optional.of(release));
        when(releaseRepository.existsByNameIgnoreCaseAndIdNot(updateRequest.name(), releaseId)).thenReturn(false);
        when(releaseRepository.save(release)).thenReturn(release);
        when(releaseMapper.toResponse(release)).thenReturn(releaseResponse);
        
        ReleaseResponse result = releaseService.update(releaseId, updateRequest);
        
        assertThat(result).isNotNull();
        assertThat(result).isEqualTo(releaseResponse);
        
        verify(releaseRepository).findById(releaseId);
        verify(releaseRepository).existsByNameIgnoreCaseAndIdNot(updateRequest.name(), releaseId);
        verify(releaseMapper).updateEntity(release, updateRequest);
        verify(releaseRepository).save(release);
        verify(releaseMapper).toResponse(release);
    }
    
    @Test
    @DisplayName("Should throw exception when updating with ID mismatch")
    void update_IdMismatch_ThrowsException() {
        UUID differentId = UUID.randomUUID();
        
        assertThatThrownBy(() -> releaseService.update(differentId, updateRequest))
            .isInstanceOf(IdMismatchException.class)
            .hasMessageContaining(differentId.toString())
            .hasMessageContaining(updateRequest.id().toString());
        
        verifyNoInteractions(releaseRepository);
        verifyNoInteractions(releaseMapper);
    }
    
    @Test
    @DisplayName("Should throw exception when updating non-existing release")
    void update_NonExistingRelease_ThrowsException() {
        when(releaseRepository.findById(releaseId)).thenReturn(Optional.empty());
        
        assertThatThrownBy(() -> releaseService.update(releaseId, updateRequest))
            .isInstanceOf(ReleaseNotFoundException.class)
            .hasMessageContaining(releaseId.toString());
        
        verify(releaseRepository).findById(releaseId);
        verifyNoMoreInteractions(releaseRepository);
        verifyNoInteractions(releaseMapper);
    }
    
    @Test
    @DisplayName("Should throw exception when updating with duplicate name")
    void update_DuplicateName_ThrowsException() {
        when(releaseRepository.findById(releaseId)).thenReturn(Optional.of(release));
        when(releaseRepository.existsByNameIgnoreCaseAndIdNot(updateRequest.name(), releaseId)).thenReturn(true);
        
        assertThatThrownBy(() -> releaseService.update(releaseId, updateRequest))
            .isInstanceOf(DuplicateReleaseNameException.class)
            .hasMessageContaining(updateRequest.name());
        
        verify(releaseRepository).findById(releaseId);
        verify(releaseRepository).existsByNameIgnoreCaseAndIdNot(updateRequest.name(), releaseId);
        verifyNoMoreInteractions(releaseRepository);
        verifyNoInteractions(releaseMapper);
    }
    
    @Test
    @DisplayName("Should delete existing release successfully")
    void deleteById_ExistingRelease_DeletesSuccessfully() {
        // No need to set up mock - deleteById will succeed without throwing exception
        
        releaseService.deleteById(releaseId);
        
        verify(releaseRepository).deleteById(releaseId);
        verify(releaseRepository, never()).existsById(any());
    }
    
    @Test
    @DisplayName("Should handle idempotent delete for non-existing release")
    void deleteById_NonExistingRelease_HandlesIdempotently() {
        doThrow(new org.springframework.dao.EmptyResultDataAccessException("Entity not found", 1))
            .when(releaseRepository).deleteById(releaseId);
        
        assertThatNoException().isThrownBy(() -> releaseService.deleteById(releaseId));
        
        verify(releaseRepository).deleteById(releaseId);
        verify(releaseRepository, never()).existsById(any());
    }
}