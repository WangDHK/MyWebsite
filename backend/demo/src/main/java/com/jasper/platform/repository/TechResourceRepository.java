package com.jasper.platform.repository;

import com.jasper.platform.entity.PublishStatus;
import com.jasper.platform.entity.TechResource;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TechResourceRepository extends JpaRepository<TechResource, Long> {

    List<TechResource> findByStatusOrderBySortAscIdAsc(PublishStatus status);
}
