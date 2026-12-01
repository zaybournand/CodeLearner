package com.learn2code.backend.user.controller;
import java.security.Principal;
import java.util.stream.StreamSupport;
import java.util.List;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import com.learn2code.backend.user.dto.*;
import com.learn2code.backend.user.model.User;
import com.learn2code.backend.user.service.UserService;
import com.learn2code.backend.auth.service.CurrentUser;
@RestController
@RequestMapping("/api/v1/users")
public class UserController {
    private final UserService users;
    private final CurrentUser current;
    public UserController(UserService users, CurrentUser current) { this.users=users; this.current=current; }
    private UserResponseDTO response(User user) { return new UserResponseDTO(user.getId(), user.getUsername(), user.getEmail()); }
    @GetMapping @PreAuthorize("hasRole('ADMIN')")
    public List<UserResponseDTO> all() { return StreamSupport.stream(users.findAllUser().spliterator(), false).map(this::response).toList(); }
    @GetMapping("/{id}")
    public UserResponseDTO get(@PathVariable Long id, Principal principal) {
        current.requireOwnerOrAdmin(principal,id); return response(users.findById(id));
    }
    @PutMapping("/{id}")
    public UserResponseDTO update(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest request, Principal principal) {
        current.requireOwnerOrAdmin(principal,id);
        User changes=new User(); changes.setUsername(request.username()); changes.setEmail(request.email()); changes.setPassword(request.password());
        return response(users.updateUser(id,changes));
    }
    @DeleteMapping("/{id}") @PreAuthorize("hasRole('ADMIN')")
    public void delete(@PathVariable Long id) { users.deleteUser(id); }
}
