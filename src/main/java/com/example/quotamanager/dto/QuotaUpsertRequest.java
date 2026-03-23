package com.example.quotamanager.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuotaUpsertRequest {

    // For POST, the client should send namespace.
    // For PUT, the server takes the namespace from the path (body.namespace is optional/ignored).
    private String namespace;

    @NotBlank
    private String cpuLimit;

    @NotBlank
    private String memoryLimit;

    @NotNull
    @Min(0)
    private Integer podLimit;
}

