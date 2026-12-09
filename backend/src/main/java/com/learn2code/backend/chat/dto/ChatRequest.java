package com.learn2code.backend.chat.dto;
import jakarta.validation.constraints.*;
public record ChatRequest(@NotBlank @Size(max=255) String message, @NotBlank @Pattern(regexp="[a-z0-9-]+") String topic) {}
