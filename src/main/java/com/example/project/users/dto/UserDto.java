package com.example.project.users.dto;

import lombok.Builder;
import lombok.Data;


import java.util.Set;


@Data
@Builder
public class UserDto {
    private Long id;
    private String username;
    private String email;
    private String mobile;
    private String customerCode;
    private Set<String> roles;
}
