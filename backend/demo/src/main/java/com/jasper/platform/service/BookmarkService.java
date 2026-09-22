package com.jasper.platform.service;

import com.jasper.platform.dto.BookmarkResponse;
import com.jasper.platform.dto.BookmarkWriteRequest;
import com.jasper.platform.entity.Bookmark;
import com.jasper.platform.entity.PublishStatus;
import com.jasper.platform.repository.BookmarkRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class BookmarkService {

    private final BookmarkRepository bookmarkRepository;

    public BookmarkService(BookmarkRepository bookmarkRepository) {
        this.bookmarkRepository = bookmarkRepository;
    }

    @Transactional(readOnly = true)
    public List<BookmarkResponse> listActiveBookmarks() {
        return bookmarkRepository.findByStatusOrderBySortAscIdAsc(PublishStatus.ACTIVE).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public BookmarkResponse getActiveBookmark(Long id) {
        return toResponse(findActiveBookmark(id));
    }

    @Transactional
    public BookmarkResponse createBookmark(BookmarkWriteRequest request) {
        Bookmark item = new Bookmark();
        applyWriteRequest(item, request);
        item.setStatus(PublishStatus.ACTIVE);
        return toResponse(bookmarkRepository.save(item));
    }

    @Transactional
    public BookmarkResponse updateBookmark(Long id, BookmarkWriteRequest request) {
        Bookmark item = findActiveBookmark(id);
        applyWriteRequest(item, request);
        return toResponse(bookmarkRepository.save(item));
    }

    @Transactional
    public void softDeleteBookmark(Long id) {
        Bookmark item = findActiveBookmark(id);
        item.setStatus(PublishStatus.INACTIVE);
        bookmarkRepository.save(item);
    }

    @Transactional(readOnly = true)
    public List<BookmarkResponse> listInactiveBookmarks() {
        return bookmarkRepository.findByStatusOrderBySortAscIdAsc(PublishStatus.INACTIVE).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public BookmarkResponse restoreBookmark(Long id) {
        Bookmark item = bookmarkRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bookmark not found"));
        if (item.getStatus() != PublishStatus.INACTIVE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Bookmark is not in trash");
        }
        item.setStatus(PublishStatus.ACTIVE);
        return toResponse(bookmarkRepository.save(item));
    }

    private void applyWriteRequest(Bookmark item, BookmarkWriteRequest request) {
        item.setTitle(request.title().trim());
        item.setSummary(blankToNull(request.summary()));
        item.setUrl(request.url().trim());
        item.setCategory(blankToNull(request.category()));
        item.setSort(request.sort());
    }

    private Bookmark findActiveBookmark(Long id) {
        Bookmark item = bookmarkRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bookmark not found"));
        if (item.getStatus() != PublishStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Bookmark not found");
        }
        return item;
    }

    private BookmarkResponse toResponse(Bookmark item) {
        return new BookmarkResponse(
                item.getId(),
                item.getTitle(),
                item.getSummary(),
                item.getUrl(),
                item.getCategory(),
                item.getSort(),
                item.getStatus(),
                item.getCreatedAt(),
                item.getUpdatedAt()
        );
    }

    private String blankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
