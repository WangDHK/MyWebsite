package com.jasper.platform.controller;

import com.jasper.platform.dto.BookmarkResponse;
import com.jasper.platform.dto.BookmarkWriteRequest;
import com.jasper.platform.service.BookmarkService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bookmarks")
public class BookmarkController {

    private final BookmarkService bookmarkService;

    public BookmarkController(BookmarkService bookmarkService) {
        this.bookmarkService = bookmarkService;
    }

    @GetMapping
    public List<BookmarkResponse> listBookmarks() {
        return bookmarkService.listActiveBookmarks();
    }

    @GetMapping("/trash")
    public List<BookmarkResponse> listTrashedBookmarks() {
        return bookmarkService.listInactiveBookmarks();
    }

    @PostMapping("/{id}/restore")
    public BookmarkResponse restoreBookmark(@PathVariable Long id) {
        return bookmarkService.restoreBookmark(id);
    }

    @GetMapping("/{id}")
    public BookmarkResponse getBookmark(@PathVariable Long id) {
        return bookmarkService.getActiveBookmark(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookmarkResponse createBookmark(@Valid @RequestBody BookmarkWriteRequest request) {
        return bookmarkService.createBookmark(request);
    }

    @PutMapping("/{id}")
    public BookmarkResponse updateBookmark(
            @PathVariable Long id,
            @Valid @RequestBody BookmarkWriteRequest request
    ) {
        return bookmarkService.updateBookmark(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBookmark(@PathVariable Long id) {
        bookmarkService.softDeleteBookmark(id);
    }
}
