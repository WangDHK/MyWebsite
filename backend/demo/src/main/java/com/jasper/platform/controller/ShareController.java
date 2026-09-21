package com.jasper.platform.controller;

import com.jasper.platform.dto.ShareResponse;
import com.jasper.platform.dto.ShareWriteRequest;
import com.jasper.platform.service.ShareService;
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
@RequestMapping("/api/shares")
public class ShareController {

    private final ShareService shareService;

    public ShareController(ShareService shareService) {
        this.shareService = shareService;
    }

    @GetMapping
    public List<ShareResponse> listShares() {
        return shareService.listActiveShares();
    }

    @GetMapping("/trash")
    public List<ShareResponse> listTrashedShares() {
        return shareService.listInactiveShares();
    }

    @PostMapping("/{id}/restore")
    public ShareResponse restoreShare(@PathVariable Long id) {
        return shareService.restoreShare(id);
    }

    @GetMapping("/{id}")
    public ShareResponse getShare(@PathVariable Long id) {
        return shareService.getActiveShare(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ShareResponse createShare(@Valid @RequestBody ShareWriteRequest request) {
        return shareService.createShare(request);
    }

    @PutMapping("/{id}")
    public ShareResponse updateShare(
            @PathVariable Long id,
            @Valid @RequestBody ShareWriteRequest request
    ) {
        return shareService.updateShare(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteShare(@PathVariable Long id) {
        shareService.softDeleteShare(id);
    }
}
