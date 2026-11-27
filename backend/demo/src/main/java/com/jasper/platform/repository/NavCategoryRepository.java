package com.jasper.platform.repository;

import com.jasper.platform.entity.NavCategory;
import com.jasper.platform.entity.PublishStatus;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NavCategoryRepository extends JpaRepository<NavCategory, Long> {

    List<NavCategory> findByStatusOrderBySortAscIdAsc(PublishStatus status);

    Optional<NavCategory> findByName(String name);
}
