package com.jasper.platform.config;

import com.jasper.platform.entity.PublishStatus;
import com.jasper.platform.entity.ShareItem;
import com.jasper.platform.repository.ShareItemRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(5)
public class ShareDataInitializer implements ApplicationRunner {

    private final ShareItemRepository shareItemRepository;

    public ShareDataInitializer(ShareItemRepository shareItemRepository) {
        this.shareItemRepository = shareItemRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (shareItemRepository.count() > 0) {
            return;
        }

        save(
                "Spring Boot 4 release notes",
                "A quick look at what changed in the latest Spring Boot line.",
                "https://spring.io/blog",
                "Spring Blog",
                1
        );
        save(
                "Vue 3 composition patterns",
                "Practical patterns for organizing script setup codebases.",
                "https://vuejs.org/guide/extras/composition-api-faq.html",
                "Vue Docs",
                2
        );
        save(
                "Effective MySQL indexing",
                "Short reminder on indexes that actually help list queries.",
                "https://dev.mysql.com/doc/",
                "MySQL Docs",
                3
        );
    }

    private void save(String title, String summary, String url, String source, int sort) {
        ShareItem item = new ShareItem();
        item.setTitle(title);
        item.setSummary(summary);
        item.setUrl(url);
        item.setSource(source);
        item.setSort(sort);
        item.setStatus(PublishStatus.ACTIVE);
        shareItemRepository.save(item);
    }
}
