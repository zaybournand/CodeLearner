package com.learn2code.backend.user.dto;
import jakarta.validation.constraints.*;
public record UpdateUserRequest(@NotBlank @Size(max=100) String username, @NotBlank @Email String email,
    @Pattern(regexp="^$|.{5,72}", message="Password must contain 5 to 72 characters") String password) {}
