package com.jasper.platform.repository;

import com.jasper.platform.entity.Navigation;
import com.jasper.platform.entity.PublishStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NavigationRepository extends JpaRepository<Navigation, Long> {

    List<Navigation> findByStatusOrderBySortAscIdAsc(PublishStatus status);

    long countByCategory_IdAndStatus(Long categoryId, PublishStatus status);

    boolean existsByCategory_IdAndUrl(Long categoryId, String url);
}

