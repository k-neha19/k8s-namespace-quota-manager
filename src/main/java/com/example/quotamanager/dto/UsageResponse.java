package com.example.quotamanager.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UsageResponse {
    private String namespace;
    private String cpuLimit;
    private String memoryLimit;
    private Integer podsAllowed;
    private Integer podsRunning;
}

