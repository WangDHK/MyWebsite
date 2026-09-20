package com.jasper.platform.config;

import com.jasper.platform.entity.DemoItem;
import com.jasper.platform.entity.DemoItemStatus;
import com.jasper.platform.repository.DemoItemRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(1)
public class DemoDataInitializer implements ApplicationRunner {

    private final DemoItemRepository demoItemRepository;

    public DemoDataInitializer(DemoItemRepository demoItemRepository) {
        this.demoItemRepository = demoItemRepository;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (demoItemRepository.count() > 0) {
            return;
        }

        DemoItem docs = new DemoItem();
        docs.setName("Platform Docs");
        docs.setDescription("Architecture and development notes for this project");
        docs.setStatus(DemoItemStatus.ACTIVE);
        docs.setSort(1);

        DemoItem api = new DemoItem();
        api.setName("REST API Smoke Test");
        api.setDescription("Returned from MySQL through Controller → Service → Repository");
        api.setStatus(DemoItemStatus.ACTIVE);
        api.setSort(2);

        demoItemRepository.save(docs);
        demoItemRepository.save(api);
    }
}
