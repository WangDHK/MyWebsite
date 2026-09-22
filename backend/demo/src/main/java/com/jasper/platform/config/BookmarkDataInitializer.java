package com.jasper.platform.config;

import com.jasper.platform.entity.Bookmark;
import com.jasper.platform.entity.PublishStatus;
import com.jasper.platform.repository.BookmarkRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(8)
public class BookmarkDataInitializer implements ApplicationRunner {

    private final BookmarkRepository bookmarkRepository;

    public BookmarkDataInitializer(BookmarkRepository bookmarkRepository) {
        this.bookmarkRepository = bookmarkRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (bookmarkRepository.count() > 0) {
            return;
        }

        save("MDN Web Docs", "Front-end reference I open most days.", "https://developer.mozilla.org/", "Docs", 1);
        save("Can I use", "Browser support checks before shipping CSS.", "https://caniuse.com/", "Tools", 2);
        save("Docker Docs", "Compose and container reference.", "https://docs.docker.com/", "Ops", 3);
    }

    private void save(String title, String summary, String url, String category, int sort) {
        Bookmark item = new Bookmark();
        item.setTitle(title);
        item.setSummary(summary);
        item.setUrl(url);
        item.setCategory(category);
        item.setSort(sort);
        item.setStatus(PublishStatus.ACTIVE);
        bookmarkRepository.save(item);
    }
}
