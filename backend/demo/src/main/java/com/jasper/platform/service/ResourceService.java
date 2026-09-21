package com.jasper.platform.service;

import com.jasper.platform.dto.ResourceResponse;
import com.jasper.platform.entity.PublishStatus;
import com.jasper.platform.entity.TechResource;
import com.jasper.platform.repository.TechResourceRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
}
