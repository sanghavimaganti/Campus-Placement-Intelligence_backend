package com.campus.placement.dto;

import jakarta.validation.constraints.*;

public class AuthDtos {

    public record StudentRegisterRequest(
        @NotBlank(message = "Name is required") String name,
        @NotBlank(message = "Roll number is required") String rollNumber,
        @NotBlank(message = "Email is required") @Email(message = "Valid email is required") String email,
        @NotBlank(message = "Password is required") String password,
        String department,
        String gender,
        @DecimalMin("0.0") @DecimalMax("10.0") Double cgpa,
        @DecimalMin("0.0") @DecimalMax("100.0") Double tenthPercentage,
        @DecimalMin("0.0") @DecimalMax("100.0") Double twelfthPercentage,
        @Min(0) Integer activeBacklogs,
        @Min(0) Integer historyOfBacklogs,
        String skills,
        Integer projectsCount,
        Integer internshipsCount,
        Integer certificationsCount
    ) {}

    public record LoginRequest(
        @NotBlank(message = "Login identifier is required") String loginId,
        @NotBlank(message = "Password is required") String password,
        String role
    ) {}

    public record UserResponse(
        Long id,
        String email,
        String name,
        String role,
        Long studentId,
        String rollNumber,
        String department,
        String token
    ) {}
}
