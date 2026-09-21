package com.jasper.platform.controller;

import com.jasper.platform.dto.NavigationLinkResponse;
import com.jasper.platform.dto.NavigationTrashLinkResponse;
import com.jasper.platform.dto.NavigationTreeResponse;
import com.jasper.platform.dto.NavigationWriteRequest;
import com.jasper.platform.service.NavigationService;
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
@RequestMapping("/api")
public class NavigationController {

    private final NavigationService navigationService;

    public NavigationController(NavigationService navigationService) {
        this.navigationService = navigationService;
    }

    @GetMapping("/navigation")
    public NavigationTreeResponse getNavigation() {
        return navigationService.getNavigationTree();
    }

    @GetMapping("/navigation/trash")
    public List<NavigationTrashLinkResponse> listTrashedLinks() {
        return navigationService.listInactiveLinks();
    }

    @PostMapping("/navigation/{id}/restore")
    public NavigationLinkResponse restoreNavigationLink(@PathVariable Long id) {
        return navigationService.restoreLink(id);
    }

    @GetMapping("/navigation/{id}")
    public NavigationLinkResponse getNavigationLink(@PathVariable Long id) {
        return navigationService.getActiveLink(id);
    }

    @PostMapping("/navigation")
    @ResponseStatus(HttpStatus.CREATED)
    public NavigationLinkResponse createNavigationLink(@Valid @RequestBody NavigationWriteRequest request) {
        return navigationService.createLink(request);
    }

    @PutMapping("/navigation/{id}")
    public NavigationLinkResponse updateNavigationLink(
            @PathVariable Long id,
            @Valid @RequestBody NavigationWriteRequest request
    ) {
        return navigationService.updateLink(id, request);
    }

    @DeleteMapping("/navigation/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteNavigationLink(@PathVariable Long id) {
        navigationService.softDeleteLink(id);
    }
}
