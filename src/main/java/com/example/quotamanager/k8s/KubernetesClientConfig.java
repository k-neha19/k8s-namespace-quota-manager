package com.example.quotamanager.k8s;

import io.fabric8.kubernetes.client.Config;
import io.fabric8.kubernetes.client.DefaultKubernetesClient;
import io.fabric8.kubernetes.client.KubernetesClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.file.Files;
import java.nio.file.Path;

@Configuration
public class KubernetesClientConfig {

    @Value("${k8s.kubeconfigPath:}")
    private String kubeconfigPath;

    @Bean(destroyMethod = "close")
    public KubernetesClient kubernetesClient() {
        try {
            if (kubeconfigPath != null && !kubeconfigPath.isBlank()) {
                Path path = Path.of(kubeconfigPath);
                if (!Files.exists(path)) {
                    throw new IllegalStateException("KUBECONFIG file not found: " + kubeconfigPath);
                }
                return new DefaultKubernetesClient(Config.fromKubeconfig(path.toString()));
            }
        } catch (Exception e) {
            // Fail fast for misconfiguration. In-cluster environments can omit KUBECONFIG.
            throw new IllegalStateException("Failed to initialize Kubernetes client", e);
        }
        return new DefaultKubernetesClient();
    }
}

