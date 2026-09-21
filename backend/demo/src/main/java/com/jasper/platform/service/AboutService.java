package com.jasper.platform.service;

import com.jasper.platform.dto.AboutResponse;
import com.jasper.platform.dto.AboutWriteRequest;
import com.jasper.platform.entity.AboutProfile;
import com.jasper.platform.entity.DeskVisibility;
import com.jasper.platform.repository.AboutProfileRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AboutService {

    private final AboutProfileRepository aboutProfileRepository;

    public AboutService(AboutProfileRepository aboutProfileRepository) {
        this.aboutProfileRepository = aboutProfileRepository;
    }

    @Transactional(readOnly = true)
    public AboutResponse getAbout() {
        return toResponse(requireProfile());
    }

    @Transactional
    public AboutResponse updateAbout(AboutWriteRequest request) {
        AboutProfile profile = requireProfile();
        profile.setDisplayName(request.displayName().trim());
        profile.setHeadline(blankToNull(request.headline()));
        profile.setBio(blankToNull(request.bio()));
        profile.setGithubUrl(blankToNull(request.githubUrl()));
        profile.setEmail(blankToNull(request.email()));
        profile.setDeskVisibility(request.deskVisibility());
        profile.setWorkStartDate(request.workStartDate());
        return toResponse(aboutProfileRepository.save(profile));
    }

    private AboutProfile requireProfile() {
        return aboutProfileRepository.findAll().stream()
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "About profile not found"));
    }

    private AboutResponse toResponse(AboutProfile profile) {
        DeskVisibility visibility = profile.getDeskVisibility() != null
                ? profile.getDeskVisibility()
                : DeskVisibility.PUBLIC;
        return new AboutResponse(
                profile.getId(),
                profile.getDisplayName(),
                profile.getHeadline(),
                profile.getBio(),
                profile.getGithubUrl(),
                profile.getEmail(),
                visibility,
                profile.getWorkStartDate(),
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
