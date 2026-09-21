package com.jasper.platform.controller;

import com.jasper.platform.dto.ShareResponse;
import com.jasper.platform.service.ShareService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/shares")
public class ShareController {

    private final ShareService shareService;

    public ShareController(ShareService shareService) {
        this.shareService = shareService;
    }

    @GetMapping
    public List<ShareResponse> listShares() {
        return shareService.listActiveShares();
    }
}
