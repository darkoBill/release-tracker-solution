package com.neon.releasetracker.unit.mapper;

import com.neon.releasetracker.domain.entity.Release;
import com.neon.releasetracker.domain.enums.ReleaseStatus;
import com.neon.releasetracker.dto.request.CreateReleaseRequest;
import com.neon.releasetracker.dto.request.UpdateReleaseRequest;
import com.neon.releasetracker.dto.response.ReleaseResponse;
import com.neon.releasetracker.mapper.ReleaseMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ReleaseMapperTest {
    
    private ReleaseMapper releaseMapper;
    
    @BeforeEach
    void setUp() {
        releaseMapper = Mappers.getMapper(ReleaseMapper.class);
    }
    
    @Test
    @DisplayName("Should map Release entity to ReleaseResponse")
    void toResponse_ValidEntity_MapsCorrectly() {
        UUID id = UUID.randomUUID();
        Instant now = Instant.now();
        Release release = Release.builder()
            .id(id)
            .name("Release 1.0")
            .description("Test release")
            .status(ReleaseStatus.CREATED)
            .releaseDate(LocalDate.of(2024, 12, 31))
            .createdAt(now)
            .lastUpdateAt(now)
            .build();
        
        ReleaseResponse response = releaseMapper.toResponse(release);
        
        assertThat(response).isNotNull();
        assertThat(response.id()).isEqualTo(id);
        assertThat(response.name()).isEqualTo("Release 1.0");
        assertThat(response.description()).isEqualTo("Test release");
        assertThat(response.status()).isEqualTo(ReleaseStatus.CREATED);
        assertThat(response.releaseDate()).isEqualTo(LocalDate.of(2024, 12, 31));
        assertThat(response.createdAt()).isEqualTo(now);
        assertThat(response.lastUpdateAt()).isEqualTo(now);
    }
    
    @Test
    @DisplayName("Should map CreateReleaseRequest to Release entity")
    void toEntity_ValidCreateRequest_MapsCorrectly() {
        CreateReleaseRequest request = new CreateReleaseRequest(
            "Release 2.0",
            "New release",
            ReleaseStatus.IN_DEVELOPMENT,
            LocalDate.of(2024, 6, 30)
        );
        
        Release release = releaseMapper.toEntity(request);
        
        assertThat(release).isNotNull();
        assertThat(release.getId()).isNull();
        assertThat(release.getName()).isEqualTo("Release 2.0");
        assertThat(release.getDescription()).isEqualTo("New release");
        assertThat(release.getStatus()).isEqualTo(ReleaseStatus.IN_DEVELOPMENT);
        assertThat(release.getReleaseDate()).isEqualTo(LocalDate.of(2024, 6, 30));
        assertThat(release.getCreatedAt()).isNull();
        assertThat(release.getLastUpdateAt()).isNull();
    }
    
    @Test
    @DisplayName("Should update Release entity from UpdateReleaseRequest")
    void updateEntity_ValidUpdateRequest_UpdatesCorrectly() {
        UUID id = UUID.randomUUID();
        Instant createdAt = Instant.now().minusSeconds(3600);
        Instant lastUpdateAt = Instant.now().minusSeconds(1800);
        
        Release release = Release.builder()
            .id(id)
            .name("Old Name")
            .description("Old Description")
            .status(ReleaseStatus.CREATED)
            .releaseDate(LocalDate.of(2024, 1, 1))
            .createdAt(createdAt)
            .lastUpdateAt(lastUpdateAt)
            .build();
        
        UpdateReleaseRequest request = new UpdateReleaseRequest(
            id,
            "New Name",
            "New Description",
            ReleaseStatus.ON_PROD,
            LocalDate.of(2024, 12, 31)
        );
        
        releaseMapper.updateEntity(release, request);
        
        assertThat(release.getId()).isEqualTo(id);
        assertThat(release.getName()).isEqualTo("New Name");
        assertThat(release.getDescription()).isEqualTo("New Description");
        assertThat(release.getStatus()).isEqualTo(ReleaseStatus.ON_PROD);
        assertThat(release.getReleaseDate()).isEqualTo(LocalDate.of(2024, 12, 31));
        assertThat(release.getCreatedAt()).isEqualTo(createdAt);
        assertThat(release.getLastUpdateAt()).isEqualTo(lastUpdateAt);
    }
    
    @Test
    @DisplayName("Should handle null description in mapping")
    void toEntity_NullDescription_MapsCorrectly() {
        CreateReleaseRequest request = new CreateReleaseRequest(
            "Release 3.0",
            null,
            ReleaseStatus.CREATED,
            LocalDate.of(2024, 3, 15)
        );
        
        Release release = releaseMapper.toEntity(request);
        
        assertThat(release).isNotNull();
        assertThat(release.getName()).isEqualTo("Release 3.0");
        assertThat(release.getDescription()).isNull();
        assertThat(release.getStatus()).isEqualTo(ReleaseStatus.CREATED);
        assertThat(release.getReleaseDate()).isEqualTo(LocalDate.of(2024, 3, 15));
    }
}