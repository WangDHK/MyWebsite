package com.jasper.platform.config;

import com.jasper.platform.entity.Project;
import com.jasper.platform.entity.PublishStatus;
import com.jasper.platform.repository.ProjectRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(3)
public class ProjectDataInitializer implements ApplicationRunner {

    private final ProjectRepository projectRepository;

    public ProjectDataInitializer(ProjectRepository projectRepository) {
        this.projectRepository = projectRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (projectRepository.count() > 0) {
            return;
        }

        save(
                "Jasper Platform",
                "Personal web platform built with Vue 3 and Spring Boot.",
                null,
                "https://github.com",
                1
        );
        save(
                "Navigation Module",
                "Category-based bookmark navigation with JWT admin and trash restore.",
                null,
                null,
                2
        );
        save(
                "Learning Lab",
                "Sandbox for practicing deployment, MySQL, and full-stack workflows.",
                "https://example.com",
                null,
                3
        );
    }

    private void save(String title, String summary, String url, String repoUrl, int sort) {
        Project project = new Project();
        project.setTitle(title);
        project.setSummary(summary);
        project.setUrl(url);
        project.setRepoUrl(repoUrl);
        project.setCoverUrl(null);
        project.setSort(sort);
        project.setStatus(PublishStatus.ACTIVE);
        projectRepository.save(project);
    }
}
