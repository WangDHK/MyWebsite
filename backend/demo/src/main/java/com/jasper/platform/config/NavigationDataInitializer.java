package com.jasper.platform.config;

import com.jasper.platform.entity.NavCategory;
import com.jasper.platform.entity.Navigation;
import com.jasper.platform.entity.PublishStatus;
import com.jasper.platform.repository.NavCategoryRepository;
import com.jasper.platform.repository.NavigationRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(2)
public class NavigationDataInitializer implements ApplicationRunner {

    private final NavCategoryRepository navCategoryRepository;
    private final NavigationRepository navigationRepository;

    public NavigationDataInitializer(
            NavCategoryRepository navCategoryRepository,
            NavigationRepository navigationRepository
    ) {
        this.navCategoryRepository = navCategoryRepository;
        this.navigationRepository = navigationRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (navCategoryRepository.count() > 0) {
            return;
        }

        NavCategory common = saveCategory("常用", 1);
        NavCategory develop = saveCategory("开发", 2);
        NavCategory learn = saveCategory("学习", 3);

        saveLink(common, "GitHub", "Code hosting and collaboration", "https://github.com", 1);
        saveLink(common, "Google", "Search and web tools", "https://www.google.com", 2);

        saveLink(develop, "Vue", "Vue.js official documentation", "https://vuejs.org", 1);
        saveLink(develop, "Spring", "Spring projects overview", "https://spring.io/projects", 2);
        saveLink(develop, "MDN", "Web platform documentation", "https://developer.mozilla.org", 3);

        saveLink(learn, "Roadmap.sh", "Developer learning roadmaps", "https://roadmap.sh", 1);
        saveLink(learn, "LeetCode", "Algorithm practice", "https://leetcode.com", 2);
    }

    private NavCategory saveCategory(String name, int sort) {
        NavCategory category = new NavCategory();
        category.setName(name);
        category.setSort(sort);
        category.setStatus(PublishStatus.ACTIVE);
        return navCategoryRepository.save(category);
    }

    private void saveLink(NavCategory category, String name, String description, String url, int sort) {
        Navigation link = new Navigation();
        link.setCategory(category);
        link.setName(name);
        link.setDescription(description);
        link.setUrl(url);
        link.setIcon(null);
        link.setSort(sort);
        link.setStatus(PublishStatus.ACTIVE);
        navigationRepository.save(link);
    }
}
