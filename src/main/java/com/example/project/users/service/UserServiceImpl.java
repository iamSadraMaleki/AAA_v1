package com.example.project.users.service;

import com.example.project.profile.changepassword.ChangePasswordRequest;
import com.example.project.profile.changepassword.PasswordLog;
import com.example.project.profile.changepassword.PasswordLogRepository;
import com.example.project.users.config.JwtService;
import com.example.project.users.model.Role;
import com.example.project.users.model.User;
import com.example.project.users.dto.*;
import com.example.project.users.Repasitory.*;
import com.example.project.users.service.UserService;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final SecureRandom random = new SecureRandom();
    private final PasswordLogRepository passwordLogRepository;

    public UserServiceImpl(UserRepository userRepository,
                           RoleRepository roleRepository,
                           PasswordLogRepository passwordLogRepository,
                           PasswordEncoder passwordEncoder,
                           AuthenticationManager authenticationManager,
                           JwtService jwtService) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.passwordLogRepository = passwordLogRepository;
    }

    @Override
    @Transactional
    public UserDto register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "username already exists");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "email already exists");
        }
        if (userRepository.existsByMobile(request.getMobile())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "mobile already exists");
        }

        String uniqueCode = generateUniqueCustomerCode();

        Role userRole = roleRepository.findByName("ROLE_USER")
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.INTERNAL_SERVER_ERROR, "ROLE_USER missing"));

        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setEmail(request.getEmail());
        user.setMobile(request.getMobile());
        user.setCustomerCode(uniqueCode);
        user.setEnabled(true);

        // افزودن رول پیش‌فرض
        user.getRoles().add(userRole);

        userRepository.save(user);
        return toDto(user);
    }

    @Override
    public AuthResponse login(LoginRequest request) {
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.getUsername(), request.getPassword())
        );
        String token = jwtService.generateToken(auth.getName());
        return new AuthResponse(token);
    }

    @Override
    public UserDto me() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated");
        }
        User user = userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        return toDto(user);
    }

    private String generateUniqueCustomerCode() {
        // 7-digit unique code between 1000000 and 9999999
        String code;
        do {
            int num = 1_000_000 + random.nextInt(9_000_000);
            code = String.valueOf(num);
        } while (userRepository.existsByCustomerCode(code));
        return code;
    }

    private UserDto toDto(User user) {
        Set<String> roles = user.getRoles().stream()
                .map(Role::getName)
                .collect(Collectors.toSet());
        UserDto dto = UserDto.builder()
                .id(user.getId())
                .username(user.getUsername())
                .email(user.getEmail())
                .mobile(user.getMobile())
                .customerCode(user.getCustomerCode())
                .roles(roles)
                .build();
        return dto;
    }
    @Override
    @Transactional
    public UserDto changePassword(ChangePasswordRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated");
        }

        User user = userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Old password is incorrect");
        }

        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "New passwords do not match");
        }

        String oldHashed = user.getPassword();
        String newHashed = passwordEncoder.encode(request.getNewPassword());

        user.setPassword(newHashed);
        userRepository.save(user);

        // ذخیره لاگ
        PasswordLog log = PasswordLog.builder()
                .username(user.getUsername())
                .oldPassword(oldHashed)
                .newPassword(newHashed)
                .changedAt(LocalDateTime.now())
                .build();
        passwordLogRepository.save(log);

        return toDto(user);
    }
}
