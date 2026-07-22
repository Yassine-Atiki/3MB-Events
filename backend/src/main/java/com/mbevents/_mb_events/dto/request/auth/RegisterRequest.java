package com.mbevents._mb_events.dto.request.auth;

import com.mbevents._mb_events.enums.UserRole;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterRequest {
    @NotBlank @Email
    private String email;
    @NotBlank @Size(min = 8, max = 100)
    private String password;
    @NotBlank @Size(max = 100)
    private String firstName;
    @NotBlank @Size(max = 100)
    private String lastName;
    private UserRole role;
    @Size(max = 255)
    private String organization;
    @Size(max = 50)
    private String phone;
}
