package com.jasper.platform.service;

import com.jasper.platform.dto.DemoItemResponse;
import com.jasper.platform.entity.DemoItem;
import com.jasper.platform.entity.DemoItemStatus;
import com.jasper.platform.repository.DemoItemRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DemoItemService {

    private final DemoItemRepository demoItemRepository;

    public DemoItemService(DemoItemRepository demoItemRepository) {
        this.demoItemRepository = demoItemRepository;
    }

    @Transactional(readOnly = true)
    public List<DemoItemResponse> listActiveItems() {
        return demoItemRepository.findByStatusOrderBySortAscIdAsc(DemoItemStatus.ACTIVE).stream()
                .map(this::toResponse)
                .toList();
    }

    private DemoItemResponse toResponse(DemoItem item) {
        return new DemoItemResponse(
                item.getId(),
                item.getName(),
                item.getDescription(),
                item.getStatus(),
                item.getSort(),
                item.getCreatedAt(),
                item.getUpdatedAt()
        );
    }
}
