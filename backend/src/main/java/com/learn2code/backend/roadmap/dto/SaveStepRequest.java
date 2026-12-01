package com.learn2code.backend.roadmap.dto;
import jakarta.validation.constraints.*;
public record SaveStepRequest(@NotBlank @Pattern(regexp="[a-z0-9-]+") String topic,
 @NotBlank @Size(max=255) String title, @Size(max=255) String description, @NotNull @Min(1) Integer stepOrder) {}
