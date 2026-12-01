package com.learn2code.backend.resource.dto;
import jakarta.validation.constraints.*;
public record CreateResourceRequest(@NotBlank @Size(max=255) String title,
 @NotBlank @Size(max=255) @Pattern(regexp="https?://[^\\s]+", message="Use an HTTP or HTTPS URL") String url,
 @Size(max=255) String description, @NotBlank @Pattern(regexp="[a-z0-9-]+") String topic) {}
