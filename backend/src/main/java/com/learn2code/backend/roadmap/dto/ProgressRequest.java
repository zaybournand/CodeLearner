package com.learn2code.backend.roadmap.dto;
import jakarta.validation.constraints.NotNull;
public record ProgressRequest(@NotNull Boolean completed) {}
