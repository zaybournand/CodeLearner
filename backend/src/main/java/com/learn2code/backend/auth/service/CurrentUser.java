package com.learn2code.backend.auth.service;
import java.security.Principal;
import org.springframework.stereotype.Service;
import org.springframework.security.access.AccessDeniedException;
import com.learn2code.backend.user.model.User;
import com.learn2code.backend.user.service.UserService;
@Service
public class CurrentUser {
    private final UserService users;
    public CurrentUser(UserService users) { this.users = users; }
    public User require(Principal principal) {
        if (principal == null) throw new AccessDeniedException("Authentication required");
        return users.findByEmail(principal.getName());
    }
    public void requireOwnerOrAdmin(Principal principal, Long id) {
        User user = require(principal);
        if (!user.getId().equals(id) && !"ADMIN".equals(user.getRole()))
            throw new AccessDeniedException("Access denied");
    }
}
