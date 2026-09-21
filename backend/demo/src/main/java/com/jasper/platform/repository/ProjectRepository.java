package com.jasper.platform.repository;

import com.jasper.platform.entity.Project;
import com.jasper.platform.entity.PublishStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectRepository extends JpaRepository<Project, Long> {

    List<Project> findByStatusOrderBySortAscIdAsc(PublishStatus status);
}
