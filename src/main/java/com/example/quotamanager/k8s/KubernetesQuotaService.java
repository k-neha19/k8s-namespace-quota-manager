package com.example.quotamanager.k8s;

import io.kubernetes.client.openapi.ApiException;
import io.kubernetes.client.openapi.apis.CoreV1Api;
import io.kubernetes.client.custom.Quantity;
import io.kubernetes.client.openapi.models.V1ObjectMeta;
import io.kubernetes.client.openapi.models.V1Pod;
import io.kubernetes.client.openapi.models.V1PodList;
import io.kubernetes.client.openapi.models.V1ResourceQuota;
import io.kubernetes.client.openapi.models.V1ResourceQuotaSpec;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class KubernetesQuotaService {

    // Fixed name ensures we can create or replace the same ResourceQuota per namespace.
    private static final String RESOURCE_QUOTA_NAME = "quota-manager";

    private final CoreV1Api coreV1Api;

    public KubernetesQuotaService(CoreV1Api coreV1Api) {
        this.coreV1Api = Objects.requireNonNull(coreV1Api);
    }

    /**
     * Generates a ResourceQuota YAML manifest string (useful for debugging / auditing).
     */
    public String generateResourceQuotaYaml(
        String namespace,
        String cpuLimit,
        String memoryLimit,
        int podLimit
    ) {
        return ""
            + "apiVersion: v1\n"
            + "kind: ResourceQuota\n"
            + "metadata:\n"
            + "  name: " + RESOURCE_QUOTA_NAME + "\n"
            + "  namespace: " + namespace + "\n"
            + "spec:\n"
            + "  hard:\n"
            + "    requests.cpu: \"" + cpuLimit + "\"\n"
            + "    requests.memory: \"" + memoryLimit + "\"\n"
            + "    count/pods: \"" + podLimit + "\"\n";
    }

    public void upsertResourceQuota(
        String namespace,
        String cpuLimit,
        String memoryLimit,
        Integer podLimit
    ) {
        // Generate manifest for auditing/debugging (apply is done via CoreV1Api object model).
        generateResourceQuotaYaml(namespace, cpuLimit, memoryLimit, podLimit != null ? podLimit : 0);

        Map<String, Quantity> hard = new HashMap<>();
        hard.put("requests.cpu", new Quantity(cpuLimit));
        hard.put("requests.memory", new Quantity(memoryLimit));
        hard.put("count/pods", new Quantity(String.valueOf(podLimit)));

        V1ResourceQuotaSpec spec = new V1ResourceQuotaSpec().hard(hard);

        V1ResourceQuota quota = new V1ResourceQuota()
            .metadata(new V1ObjectMeta()
                .name(RESOURCE_QUOTA_NAME)
                .namespace(namespace))
            .spec(spec);

        try {
            V1ResourceQuota existing = coreV1Api
                .readNamespacedResourceQuota(RESOURCE_QUOTA_NAME, namespace)
                .execute();

            if (existing != null && existing.getMetadata() != null) {
                // Required for optimistic concurrency on updates.
                quota.getMetadata().setResourceVersion(existing.getMetadata().getResourceVersion());
            }

            coreV1Api.replaceNamespacedResourceQuota(RESOURCE_QUOTA_NAME, namespace, quota).execute();
        } catch (ApiException ex) {
            if (ex.getCode() == 404) {
                try {
                    coreV1Api.createNamespacedResourceQuota(namespace, quota).execute();
                    return;
                } catch (ApiException createEx) {
                    throw new IllegalStateException(
                        "Failed to create ResourceQuota for namespace: " + namespace,
                        createEx
                    );
                }
            }
            throw new IllegalStateException(
                "Failed to update ResourceQuota for namespace: " + namespace,
                ex
            );
        }
    }

    public int countRunningPods(String namespace) {
        V1PodList podList;
        try {
            podList = coreV1Api.listNamespacedPod(namespace).execute();
        } catch (ApiException ex) {
            throw new IllegalStateException("Failed to list pods in namespace: " + namespace, ex);
        }

        List<V1Pod> pods = podList != null ? podList.getItems() : List.of();
        int running = 0;
        for (V1Pod pod : pods) {
            if (pod == null || pod.getStatus() == null) continue;
            String phase = pod.getStatus().getPhase();
            if (phase != null && "Running".equalsIgnoreCase(phase)) {
                running++;
            }
        }
        return running;
    }
}

