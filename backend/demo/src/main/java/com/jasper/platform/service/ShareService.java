package com.jasper.platform.service;

import com.jasper.platform.dto.ShareResponse;
import com.jasper.platform.dto.ShareWriteRequest;
import com.jasper.platform.entity.PublishStatus;
import com.jasper.platform.entity.ShareItem;
import com.jasper.platform.repository.ShareItemRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ShareService {

    private final ShareItemRepository shareItemRepository;

    public ShareService(ShareItemRepository shareItemRepository) {
        this.shareItemRepository = shareItemRepository;
    }

    @Transactional(readOnly = true)
    public List<ShareResponse> listActiveShares() {
        return shareItemRepository.findByStatusOrderBySortAscIdAsc(PublishStatus.ACTIVE).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ShareResponse getActiveShare(Long id) {
        return toResponse(findActiveShare(id));
    }

    @Transactional
    public ShareResponse createShare(ShareWriteRequest request) {
        ShareItem item = new ShareItem();
        applyWriteRequest(item, request);
        item.setStatus(PublishStatus.ACTIVE);
        ShareItem saved = shareItemRepository.save(item);
        return toResponse(saved);
    }

    @Transactional
    public ShareResponse updateShare(Long id, ShareWriteRequest request) {
        ShareItem item = findActiveShare(id);
        applyWriteRequest(item, request);
        ShareItem saved = shareItemRepository.save(item);
        return toResponse(saved);
    }

    @Transactional
    public void softDeleteShare(Long id) {
        ShareItem item = findActiveShare(id);
        item.setStatus(PublishStatus.INACTIVE);
        shareItemRepository.save(item);
    }

    @Transactional(readOnly = true)
    public List<ShareResponse> listInactiveShares() {
        return shareItemRepository.findByStatusOrderBySortAscIdAsc(PublishStatus.INACTIVE).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ShareResponse restoreShare(Long id) {
        ShareItem item = shareItemRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Share not found"));
        if (item.getStatus() != PublishStatus.INACTIVE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Share is not in trash");
        }
        item.setStatus(PublishStatus.ACTIVE);
        ShareItem saved = shareItemRepository.save(item);
        return toResponse(saved);
    }

    private void applyWriteRequest(ShareItem item, ShareWriteRequest request) {
        item.setTitle(request.title().trim());
        item.setSummary(blankToNull(request.summary()));
        item.setUrl(blankToNull(request.url()));
        item.setSource(blankToNull(request.source()));
        item.setSort(request.sort());
    }

    private ShareItem findActiveShare(Long id) {
        ShareItem item = shareItemRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Share not found"));
        if (item.getStatus() != PublishStatus.ACTIVE) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Share not found");
        }
        return item;
    }

    private ShareResponse toResponse(ShareItem item) {
        return new ShareResponse(
                item.getId(),
                item.getTitle(),
                item.getSummary(),
                item.getUrl(),
                item.getSource(),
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
