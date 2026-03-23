package com.example.quotamanager.service;

import com.example.quotamanager.dto.QuotaResponse;
import com.example.quotamanager.dto.QuotaUpsertRequest;
import com.example.quotamanager.dto.UsageResponse;
import com.example.quotamanager.entity.ResourceQuotaConfig;
import com.example.quotamanager.exception.QuotaAlreadyExistsException;
import com.example.quotamanager.exception.QuotaNotFoundException;
import com.example.quotamanager.k8s.KubernetesQuotaService;
import com.example.quotamanager.repository.ResourceQuotaConfigRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class QuotaService {

    private final ResourceQuotaConfigRepository quotaRepository;
    private final KubernetesQuotaService kubernetesQuotaService;

    public QuotaService(
        ResourceQuotaConfigRepository quotaRepository,
        KubernetesQuotaService kubernetesQuotaService
    ) {
        this.quotaRepository = quotaRepository;
        this.kubernetesQuotaService = kubernetesQuotaService;
    }

    public QuotaResponse createQuota(QuotaUpsertRequest request) {
        String namespace = normalizeNamespace(request.getNamespace());

        ResourceQuotaConfig existing = quotaRepository
            .findByNamespace(namespace)
            .orElse(null);

        if (existing != null) {
            throw new QuotaAlreadyExistsException(namespace);
        }

        ResourceQuotaConfig config = ResourceQuotaConfig.builder()
            .namespace(namespace)
            .cpuLimit(request.getCpuLimit())
            .memoryLimit(request.getMemoryLimit())
            .podLimit(request.getPodLimit())
            .build();

        ResourceQuotaConfig saved = quotaRepository.save(config);

        // Sync to Kubernetes after DB update.
        kubernetesQuotaService.upsertResourceQuota(
            namespace,
            request.getCpuLimit(),
            request.getMemoryLimit(),
            request.getPodLimit()
        );

        return map(saved);
    }

    public QuotaResponse updateQuota(String namespace, QuotaUpsertRequest request) {
        String ns = normalizeNamespace(namespace);

        ResourceQuotaConfig existing = quotaRepository
            .findByNamespace(ns)
            .orElseThrow(() -> new QuotaNotFoundException(ns));

        existing.setCpuLimit(request.getCpuLimit());
        existing.setMemoryLimit(request.getMemoryLimit());
        existing.setPodLimit(request.getPodLimit());

        ResourceQuotaConfig saved = quotaRepository.save(existing);

        // Sync to Kubernetes after DB update.
        kubernetesQuotaService.upsertResourceQuota(
            ns,
            request.getCpuLimit(),
            request.getMemoryLimit(),
            request.getPodLimit()
        );

        return map(saved);
    }

    public QuotaResponse getQuota(String namespace) {
        String ns = normalizeNamespace(namespace);
        ResourceQuotaConfig config = quotaRepository
            .findByNamespace(ns)
            .orElseThrow(() -> new QuotaNotFoundException(ns));
        return map(config);
    }

    public UsageResponse getUsage(String namespace) {
        String ns = normalizeNamespace(namespace);

        ResourceQuotaConfig config = quotaRepository
            .findByNamespace(ns)
            .orElseThrow(() -> new QuotaNotFoundException(ns));

        int podsRunning = kubernetesQuotaService.countRunningPods(ns);

        return UsageResponse.builder()
            .namespace(ns)
            .cpuLimit(config.getCpuLimit())
            .memoryLimit(config.getMemoryLimit())
            .podsAllowed(config.getPodLimit())
            .podsRunning(podsRunning)
            .build();
    }

    private static String normalizeNamespace(String namespace) {
        if (namespace == null || namespace.isBlank()) {
            throw new IllegalArgumentException("namespace must not be blank");
        }
        return namespace.trim();
    }

    private static QuotaResponse map(ResourceQuotaConfig config) {
        LocalDateTime createdAt = config.getCreatedAt();
        return QuotaResponse.builder()
            .namespace(config.getNamespace())
            .cpuLimit(config.getCpuLimit())
            .memoryLimit(config.getMemoryLimit())
            .podLimit(config.getPodLimit())
            .createdAt(createdAt)
            .build();
    }
}

