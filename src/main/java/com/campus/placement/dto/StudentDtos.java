package com.campus.placement.dto;

import jakarta.validation.constraints.*;
import java.util.List;

public class StudentDtos {

    public record StudentCreateRequest(
        @NotBlank(message = "Roll number is required") String rollNumber,
        @NotBlank(message = "Name is required") String name,
        @NotBlank(message = "Email is required") @Email(message = "Invalid email format") String email,
        String gender,
        @NotBlank(message = "Department is required") String department,
        @NotNull @DecimalMin("0.0") @DecimalMax("10.0") Double cgpa,
        @NotNull @DecimalMin("0.0") @DecimalMax("100.0") Double tenthPercentage,
        @NotNull @DecimalMin("0.0") @DecimalMax("100.0") Double twelfthPercentage,
        @Min(0) Integer activeBacklogs,
        @Min(0) Integer historyOfBacklogs,
        String skills,
        @Min(0) Integer projectsCount,
        @Min(0) Integer internshipsCount,
        @Min(0) Integer certificationsCount,
        String placementStatus,
        String placedCompany,
        Double packageLpa
    ) {}

    public record StudentUpdateRequest(
        String name,
        String email,
        String gender,
        String department,
        @DecimalMin("0.0") @DecimalMax("10.0") Double cgpa,
        @DecimalMin("0.0") @DecimalMax("100.0") Double tenthPercentage,
        @DecimalMin("0.0") @DecimalMax("100.0") Double twelfthPercentage,
        @Min(0) Integer activeBacklogs,
        @Min(0) Integer historyOfBacklogs,
        String skills,
        @Min(0) Integer projectsCount,
        @Min(0) Integer internshipsCount,
        @Min(0) Integer certificationsCount,
        String placementStatus,
        String placedCompany,
        Double packageLpa
    ) {}

    public record StudentResponse(
        Long id,
        String rollNumber,
        String name,
        String email,
        String gender,
        String department,
        Double cgpa,
        Double tenthPercentage,
        Double twelfthPercentage,
        Integer activeBacklogs,
        Integer historyOfBacklogs,
        String skills,
        Integer projectsCount,
        Integer internshipsCount,
        Integer certificationsCount,
        String placementStatus,
        String placedCompany,
        Double packageLpa,
        Double readinessScore
    ) {}

    public record EligibleDriveSummary(
        Long driveId,
        String companyName,
        String role,
        String tier,
        Double packageLpa,
        Boolean isEligible,
        List<String> reasons,
        Double skillMatchPercentage,
        List<String> matchedSkills,
        List<String> missingSkills
    ) {}

    public record StudentDetailResponse(
        Long id,
        String rollNumber,
        String name,
        String email,
        String gender,
        String department,
        Double cgpa,
        Double tenthPercentage,
        Double twelfthPercentage,
        Integer activeBacklogs,
        Integer historyOfBacklogs,
        String skills,
        Integer projectsCount,
        Integer internshipsCount,
        Integer certificationsCount,
        String placementStatus,
        String placedCompany,
        Double packageLpa,
        Double readinessScore,
        List<EligibleDriveSummary> eligibleDrives
    ) {}

    public record BulkUploadResponse(
        String message,
        int importedNew,
        int updatedExisting
    ) {}
}
