package com.example.project.users.web;



import com.example.project.profile.changepassword.ChangePasswordRequest;
import com.example.project.users.dto.UserDto;
import com.example.project.users.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;


    @GetMapping("/me")
    public ResponseEntity<UserDto> me() {
        return ResponseEntity.ok(userService.me());
    }


    @GetMapping("/admin-only")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<String> adminOnly() {
        return ResponseEntity.ok("Hello Admin");
    }


    @GetMapping("/business-only")
    @PreAuthorize("hasAuthority('ROLE_BUSINESS')")
    public ResponseEntity<String> businessOnly() {
        return ResponseEntity.ok("Hello Business");
    }

    @PutMapping("/change-password")
    public ResponseEntity<UserDto> changePassword(@RequestBody ChangePasswordRequest request) {
        return ResponseEntity.ok(userService.changePassword(request));
    }
}