package com.example.quotamanager.service;

import com.example.quotamanager.dto.QuotaResponse;
import com.example.quotamanager.dto.QuotaUpsertRequest;
import com.example.quotamanager.dto.UsageResponse;
import com.example.quotamanager.entity.ResourceQuotaConfig;
import com.example.quotamanager.k8s.KubernetesQuotaService;
import com.example.quotamanager.repository.ResourceQuotaConfigRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class QuotaServiceTest {

    @Mock
    private ResourceQuotaConfigRepository quotaRepository;

    @Mock
    private KubernetesQuotaService kubernetesQuotaService;

    @InjectMocks
    private QuotaService quotaService;

    @Test
    void createQuota_createsAndSyncsResourceQuota() {
        QuotaUpsertRequest request = QuotaUpsertRequest.builder()
            .namespace("dev")
            .cpuLimit("4")
            .memoryLimit("8Gi")
            .podLimit(10)
            .build();

        when(quotaRepository.findByNamespace("dev")).thenReturn(Optional.empty());
        when(quotaRepository.save(any(ResourceQuotaConfig.class))).thenAnswer(invocation -> {
            ResourceQuotaConfig cfg = invocation.getArgument(0);
            cfg.setCreatedAt(LocalDateTime.of(2026, 3, 23, 0, 0));
            cfg.setId(1L);
            return cfg;
        });

        QuotaResponse response = quotaService.createQuota(request);

        assertEquals("dev", response.getNamespace());
        assertEquals("4", response.getCpuLimit());
        assertEquals("8Gi", response.getMemoryLimit());
        assertEquals(10, response.getPodLimit());
        assertNotNull(response.getCreatedAt());

        verify(kubernetesQuotaService).upsertResourceQuota("dev", "4", "8Gi", 10);
    }

    @Test
    void getUsage_returnsPodsRunningFromKubernetes() {
        ResourceQuotaConfig config = ResourceQuotaConfig.builder()
            .id(1L)
            .namespace("dev")
            .cpuLimit("4")
            .memoryLimit("8Gi")
            .podLimit(10)
            .createdAt(LocalDateTime.of(2026, 3, 23, 0, 0))
            .build();

        when(quotaRepository.findByNamespace("dev")).thenReturn(Optional.of(config));
        when(kubernetesQuotaService.countRunningPods("dev")).thenReturn(3);

        UsageResponse usage = quotaService.getUsage("dev");

        assertEquals("dev", usage.getNamespace());
        assertEquals("4", usage.getCpuLimit());
        assertEquals("8Gi", usage.getMemoryLimit());
        assertEquals(10, usage.getPodsAllowed());
        assertEquals(3, usage.getPodsRunning());
    }
}

