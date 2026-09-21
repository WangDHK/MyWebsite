package com.jasper.platform.service;

import com.jasper.platform.dto.ResourceResponse;
import com.jasper.platform.dto.ResourceWriteRequest;
import com.jasper.platform.entity.PublishStatus;
import com.jasper.platform.entity.TechResource;
import com.jasper.platform.repository.TechResourceRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ResourceService {

    private final TechResourceRepository techResourceRepository;

    public ResourceService(TechResourceRepository techResourceRepository) {
        this.techResourceRepository = techResourceRepository;
    }

    @Transactional(readOnly = true)
    public List<ResourceResponse> listActiveResources() {
        return techResourceRepository.findByStatusOrderBySortAscIdAsc(PublishStatus.ACTIVE).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ResourceResponse getActiveResource(Long id) {
        return toResponse(findActiveResource(id));
    }

    @Transactional
    public ResourceResponse createResource(ResourceWriteRequest request) {
        TechResource resource = new TechResource();
        applyWriteRequest(resource, request);
        resource.setStatus(PublishStatus.ACTIVE);
        TechResource saved = techResourceRepository.save(resource);
        return toResponse(saved);
    }

    @Transactional
    public ResourceResponse updateResource(Long id, ResourceWriteRequest request) {
        TechResource resource = findActiveResource(id);
        applyWriteRequest(resource, request);
        TechResource saved = techResourceRepository.save(resource);
        return toResponse(saved);
    }

    @Transactional
    public void softDeleteResource(Long id) {
        TechResource resource = findActiveResource(id);
        resource.setStatus(PublishStatus.INACTIVE);
        techResourceRepository.save(resource);
    }

    @Transactional(readOnly = true)
    public List<ResourceResponse> listInactiveResources() {
        return techResourceRepository.findByStatusOrderBySortAscIdAsc(PublishStatus.INACTIVE).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ResourceResponse restoreResource(Long id) {
        TechResource resource = techResourceRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Resource not found"));
        if (resource.getStatus() != PublishStatus.INACTIVE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Resource is not in trash");
        }
        resource.setStatus(PublishStatus.ACTIVE);
        TechResource saved = techResourceRepository.save(resource);
        return toResponse(saved);
    }

    private void applyWriteRequest(TechResource resource, ResourceWriteRequest request) {
        resource.setTitle(request.title().trim());
        resource.setSummary(blankToNull(request.summary()));
        resource.setUrl(blankToNull(request.url()));
        resource.setCategory(blankToNull(request.category()));
        resource.setSort(request.sort());
    }

    private TechResource findActiveResource(Long id) {
        TechResource resource = techResourceRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Resource not found"));
        if (resource.getStatus() != PublishStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Resource not found");
        }
        return resource;
    }

    private ResourceResponse toResponse(TechResource resource) {
        return new ResourceResponse(
                resource.getId(),
                resource.getTitle(),
                resource.getSummary(),
                resource.getUrl(),
                resource.getCategory(),
                resource.getSort(),
                resource.getStatus(),
                resource.getCreatedAt(),
                resource.getUpdatedAt()
        );
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
