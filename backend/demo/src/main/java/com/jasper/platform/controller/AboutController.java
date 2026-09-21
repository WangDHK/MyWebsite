package com.jasper.platform.controller;

import com.jasper.platform.dto.AboutResponse;
import com.jasper.platform.dto.AboutWriteRequest;
import com.jasper.platform.service.AboutService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/about")
public class AboutController {

    private final AboutService aboutService;

    public AboutController(AboutService aboutService) {
        this.aboutService = aboutService;
    }

    @GetMapping
    public AboutResponse getAbout() {
        return aboutService.getAbout();
    }

    @PutMapping
    public AboutResponse updateAbout(@Valid @RequestBody AboutWriteRequest request) {
        return aboutService.updateAbout(request);
    }
}
