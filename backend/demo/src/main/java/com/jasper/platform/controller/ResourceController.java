package com.jasper.platform.controller;

import com.jasper.platform.dto.ResourceResponse;
import com.jasper.platform.dto.ResourceWriteRequest;
import com.jasper.platform.service.ResourceService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/resources")
public class ResourceController {

    private final ResourceService resourceService;

    public ResourceController(ResourceService resourceService) {
        this.resourceService = resourceService;
    }

    @GetMapping
    public List<ResourceResponse> listResources() {
        return resourceService.listActiveResources();
    }

    @GetMapping("/trash")
    public List<ResourceResponse> listTrashedResources() {
        return resourceService.listInactiveResources();
    }

    @PostMapping("/{id}/restore")
    public ResourceResponse restoreResource(@PathVariable Long id) {
        return resourceService.restoreResource(id);
    }

    @GetMapping("/{id}")
    public ResourceResponse getResource(@PathVariable Long id) {
        return resourceService.getActiveResource(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ResourceResponse createResource(@Valid @RequestBody ResourceWriteRequest request) {
        return resourceService.createResource(request);
    }

    @PutMapping("/{id}")
    public ResourceResponse updateResource(
            @PathVariable Long id,
            @Valid @RequestBody ResourceWriteRequest request
    ) {
        return resourceService.updateResource(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteResource(@PathVariable Long id) {
        resourceService.softDeleteResource(id);
    }
}
