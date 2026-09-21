package com.jasper.platform.repository;

import com.jasper.platform.entity.PublishStatus;
import com.jasper.platform.entity.ShareItem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShareItemRepository extends JpaRepository<ShareItem, Long> {

    List<ShareItem> findByStatusOrderBySortAscIdAsc(PublishStatus status);
}
