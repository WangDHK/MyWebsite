package com.jasper.platform.service;

import com.jasper.platform.dto.ShareResponse;
import com.jasper.platform.entity.PublishStatus;
import com.jasper.platform.entity.ShareItem;
import com.jasper.platform.repository.ShareItemRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
}
