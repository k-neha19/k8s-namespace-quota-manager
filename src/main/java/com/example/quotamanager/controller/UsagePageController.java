package com.example.quotamanager.controller;

import com.example.quotamanager.dto.UsageResponse;
import com.example.quotamanager.service.QuotaService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class UsagePageController {

    private final QuotaService quotaService;

    public UsagePageController(QuotaService quotaService) {
        this.quotaService = quotaService;
    }

    @GetMapping("/usage-page/{namespace}")
    public String usagePage(@PathVariable String namespace, Model model) {
        UsageResponse usage = quotaService.getUsage(namespace);
        model.addAttribute("usage", usage);
        return "usage";
    }
}

