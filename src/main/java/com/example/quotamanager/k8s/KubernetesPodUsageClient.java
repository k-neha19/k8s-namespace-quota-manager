package com.example.quotamanager.k8s;

import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
@ConditionalOnProperty(name = "k8s.enabled", havingValue = "true")
public class KubernetesPodUsageClient {

    private final KubernetesClient kubernetesClient;

    public KubernetesPodUsageClient(KubernetesClient kubernetesClient) {
        this.kubernetesClient = kubernetesClient;
    }

    public int countRunningPods(String namespace) {
        return kubernetesClient
                .pods()
                .inNamespace(namespace)
                .list()
                .getItems()
                .stream()
                .map(Pod::getStatus)
                .filter(Objects::nonNull)
                .map(status -> status.getPhase())
                .filter(Objects::nonNull)
                .map(String::toLowerCase)
                .map(phase -> phase.equals("running") ? 1 : 0)
                .reduce(0, Integer::sum);
    }
}