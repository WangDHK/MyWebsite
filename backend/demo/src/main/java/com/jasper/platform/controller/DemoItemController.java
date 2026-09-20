package com.jasper.platform.controller;

import com.jasper.platform.dto.DemoItemResponse;
import com.jasper.platform.service.DemoItemService;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class DemoItemController {

    private final DemoItemService demoItemService;

    public DemoItemController(DemoItemService demoItemService) {
        this.demoItemService = demoItemService;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }

    @GetMapping("/demo-items")
    public List<DemoItemResponse> listDemoItems() {
        return demoItemService.listActiveItems();
    }
}
