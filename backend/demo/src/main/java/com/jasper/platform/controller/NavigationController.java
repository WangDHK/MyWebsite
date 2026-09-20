package com.jasper.platform.controller;

import com.jasper.platform.dto.NavigationTreeResponse;
import com.jasper.platform.service.NavigationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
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
}
