package com.jasper.platform.repository;

import com.jasper.platform.entity.DemoItem;
import com.jasper.platform.entity.DemoItemStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DemoItemRepository extends JpaRepository<DemoItem, Long> {

    List<DemoItem> findByStatusOrderBySortAscIdAsc(DemoItemStatus status);
}
