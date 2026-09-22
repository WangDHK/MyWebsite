package com.jasper.platform.repository;

import com.jasper.platform.entity.Bookmark;
import com.jasper.platform.entity.PublishStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookmarkRepository extends JpaRepository<Bookmark, Long> {

    List<Bookmark> findByStatusOrderBySortAscIdAsc(PublishStatus status);
}
