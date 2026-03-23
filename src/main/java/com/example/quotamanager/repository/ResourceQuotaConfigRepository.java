package com.example.quotamanager.repository;

import com.example.quotamanager.entity.ResourceQuotaConfig;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ResourceQuotaConfigRepository extends JpaRepository<ResourceQuotaConfig, Long> {
    Optional<ResourceQuotaConfig> findByNamespace(String namespace);
}

