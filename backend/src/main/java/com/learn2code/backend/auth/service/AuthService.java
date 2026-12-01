package com.learn2code.backend.auth.service;

import org.springframework.stereotype.Service;

import com.learn2code.backend.auth.dto.LoginRequestDTO;
import com.learn2code.backend.auth.dto.LoginResponseDTO;
import com.learn2code.backend.user.dto.UserRequestDTO;
import com.learn2code.backend.user.dto.UserResponseDTO;
import com.learn2code.backend.user.model.User;
import com.learn2code.backend.user.service.UserService;

@Service
public class AuthService {

    public AuthService(UserService userService) {
        this.userService = userService;
    }

    private final UserService userService;

    public LoginResponseDTO loginUser(LoginRequestDTO loginRequestDTO) {

        User user = userService.findByEmail(loginRequestDTO.getEmail());

        return new LoginResponseDTO(
                user.getId(),
                user.getEmail(),
                user.getUsername(),
                user.getRole()
        );
    }

    public UserResponseDTO registerNewUser(UserRequestDTO request) {
        return userService.createUser(request);
    }
}
