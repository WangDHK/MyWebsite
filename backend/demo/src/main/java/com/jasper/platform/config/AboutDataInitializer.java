package com.jasper.platform.config;

import com.jasper.platform.entity.AboutProfile;
import com.jasper.platform.entity.DeskVisibility;
import com.jasper.platform.repository.AboutProfileRepository;
import java.time.LocalDate;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(7)
public class AboutDataInitializer implements ApplicationRunner {

    private final AboutProfileRepository aboutProfileRepository;

    public AboutDataInitializer(AboutProfileRepository aboutProfileRepository) {
        this.aboutProfileRepository = aboutProfileRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (aboutProfileRepository.count() == 0) {
            AboutProfile profile = new AboutProfile();
            profile.setDisplayName("Jasper");
            profile.setHeadline("Building a maintainable personal web platform.");
            profile.setBio(
                    """
                    I use this site to practice full-stack development and ops basics:
                    Vue 3, Spring Boot, MySQL, JWT admin, and vertical-slice delivery.

                    The goal is a long-lived personal platform that stays easy to extend
                    without rewriting the whole stack for each new idea.
                    """.strip()
            );
            profile.setGithubUrl("https://github.com");
            profile.setEmail(null);
            profile.setDeskVisibility(DeskVisibility.PUBLIC);
            profile.setWorkStartDate(LocalDate.of(2024, 1, 1));
            aboutProfileRepository.save(profile);
            return;
        }

        for (AboutProfile profile : aboutProfileRepository.findAll()) {
            boolean dirty = false;
            if (profile.getDeskVisibility() == null
                    || profile.getDeskVisibility() != DeskVisibility.PUBLIC) {
                profile.setDeskVisibility(DeskVisibility.PUBLIC);
                dirty = true;
            }
            if (profile.getWorkStartDate() == null) {
                profile.setWorkStartDate(LocalDate.of(2024, 1, 1));
                dirty = true;
            }
            if (dirty) {
                aboutProfileRepository.save(profile);
            }
        }
    }
}
