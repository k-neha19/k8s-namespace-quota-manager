package com.example.quotamanager.controller;

import com.example.quotamanager.dto.QuotaResponse;
import com.example.quotamanager.dto.QuotaUpsertRequest;
import com.example.quotamanager.dto.UsageResponse;
import com.example.quotamanager.service.QuotaService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class QuotaController {

    private final QuotaService quotaService;

    public QuotaController(QuotaService quotaService) {
        this.quotaService = quotaService;
    }

    @PostMapping({"/api/quotas", "/quota"})
    public ResponseEntity<QuotaResponse> createQuota(@Valid @RequestBody QuotaUpsertRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(quotaService.createQuota(request));
    }

    @PutMapping({"/api/quotas/{namespace}", "/quota/{namespace}"})
    public ResponseEntity<QuotaResponse> updateQuota(
        @PathVariable String namespace,
        @Valid @RequestBody QuotaUpsertRequest request
    ) {
        return ResponseEntity.ok(quotaService.updateQuota(namespace, request));
    }

    @GetMapping({"/api/quotas/{namespace}", "/quota/{namespace}"})
    public ResponseEntity<QuotaResponse> getQuota(@PathVariable String namespace) {
        return ResponseEntity.ok(quotaService.getQuota(namespace));
    }

    @GetMapping({"/api/usage/{namespace}", "/usage/{namespace}"})
    public ResponseEntity<UsageResponse> getUsage(@PathVariable String namespace) {
        return ResponseEntity.ok(quotaService.getUsage(namespace));
    }
}

