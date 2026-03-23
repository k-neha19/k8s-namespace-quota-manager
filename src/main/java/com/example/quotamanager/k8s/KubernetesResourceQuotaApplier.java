package com.example.quotamanager.k8s;

import io.fabric8.kubernetes.api.model.Quantity;
import io.fabric8.kubernetes.api.model.ResourceQuota;
import io.fabric8.kubernetes.api.model.ResourceQuotaBuilder;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class KubernetesResourceQuotaApplier {

    // Fixed name ensures we can create or replace the same ResourceQuota object per namespace.
    private static final String RESOURCE_QUOTA_NAME = "quota-manager";

    private final KubernetesClient kubernetesClient;

    public KubernetesResourceQuotaApplier(KubernetesClient kubernetesClient) {
        this.kubernetesClient = Objects.requireNonNull(kubernetesClient);
    }

    public void upsertResourceQuota(
        String namespace,
        String cpuLimit,
        String memoryLimit,
        Integer podLimit
    ) {
        ResourceQuota quota = new ResourceQuotaBuilder()
            .withNewMetadata()
            .withName(RESOURCE_QUOTA_NAME)
            .endMetadata()
            .withNewSpec()
            // Kubernetes ResourceQuota uses "limits.cpu" and "limits.memory" for limit keys.
            .addToHard("limits.cpu", new Quantity(cpuLimit))
            .addToHard("limits.memory", new Quantity(memoryLimit))
            .addToHard("pods", new Quantity(String.valueOf(podLimit)))
            .endSpec()
            .build();

        kubernetesClient
            .resourceQuotas()
            .inNamespace(namespace)
            .resource(quota)
            .createOrReplace();
    }
}

