package com.neon.releasetracker.mapper;

import com.neon.releasetracker.domain.entity.Release;
import com.neon.releasetracker.dto.request.CreateReleaseRequest;
import com.neon.releasetracker.dto.request.UpdateReleaseRequest;
import com.neon.releasetracker.dto.response.ReleaseResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring", nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
public interface ReleaseMapper {
    
    ReleaseResponse toResponse(Release release);
    
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "lastUpdateAt", ignore = true)
    Release toEntity(CreateReleaseRequest request);
    
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "lastUpdateAt", ignore = true)
    void updateEntity(@MappingTarget Release release, UpdateReleaseRequest request);
}