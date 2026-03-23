package com.example.quotamanager.k8s;

import io.kubernetes.client.openapi.ApiClient;
import io.kubernetes.client.openapi.apis.CoreV1Api;
import io.kubernetes.client.util.ClientBuilder;
import io.kubernetes.client.util.Config;
import io.kubernetes.client.util.KubeConfig;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;


@Configuration
public class KubernetesApiClientConfig {
    @Value("${k8s.kubeconfigPath:}")
    private String kubeconfigPath;

    @Bean
    public ApiClient apiClient() {
        try {
            if (kubeconfigPath != null && !kubeconfigPath.isBlank()) {
                try (InputStreamReader reader = new InputStreamReader(
                    new FileInputStream(kubeconfigPath),
                    StandardCharsets.UTF_8
                )) {
                    KubeConfig kubeConfig = KubeConfig.loadKubeConfig(reader);
                    return ClientBuilder.kubeconfig(kubeConfig).build();
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load kubeconfig from path: " + kubeconfigPath, e);
        }

        // Fallback: supports in-cluster config when running inside Kubernetes,
        // and commonly uses $KUBECONFIG when present for local runs.
        try {
            return Config.defaultClient();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to initialize Kubernetes client", e);
        }
    }

    @Bean
    public CoreV1Api coreV1Api(ApiClient apiClient) {
        return new CoreV1Api(apiClient);
    }
}

