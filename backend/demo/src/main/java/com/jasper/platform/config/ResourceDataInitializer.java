package com.jasper.platform.config;

import com.jasper.platform.entity.PublishStatus;
import com.jasper.platform.entity.TechResource;
import com.jasper.platform.repository.TechResourceRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(4)
public class ResourceDataInitializer implements ApplicationRunner {

    private final TechResourceRepository techResourceRepository;

    public ResourceDataInitializer(TechResourceRepository techResourceRepository) {
        this.techResourceRepository = techResourceRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (techResourceRepository.count() > 0) {
            return;
        }

        save(
                "MDN Web Docs",
                "Authoritative reference for HTML, CSS, and JavaScript.",
                "https://developer.mozilla.org",
                "Docs",
                1
        );
        save(
                "Spring Guides",
                "Official Spring Boot getting-started tutorials.",
                "https://spring.io/guides",
                "Backend",
                2
        );
        save(
                "Vue Docs",
                "Vue 3 official documentation and examples.",
                "https://vuejs.org",
                "Frontend",
                3
        );
    }

    private void save(String title, String summary, String url, String category, int sort) {
        TechResource resource = new TechResource();
        resource.setTitle(title);
        resource.setSummary(summary);
        resource.setUrl(url);
        resource.setCategory(category);
        resource.setSort(sort);
        resource.setStatus(PublishStatus.ACTIVE);
        techResourceRepository.save(resource);
    }
}
