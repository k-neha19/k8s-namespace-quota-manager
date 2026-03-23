package com.example.quotamanager.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuotaResponse {
    private String namespace;
    private String cpuLimit;
    private String memoryLimit;
    private Integer podLimit;
    private LocalDateTime createdAt;
}

