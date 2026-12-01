package com.learn2code.backend.resource.dto;
import jakarta.validation.constraints.*;
public record RateResourceRequest(@NotNull @Min(1) @Max(10) Integer score) {}
