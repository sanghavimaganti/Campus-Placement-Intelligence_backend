package com.campus.placement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class CompanyDtos {

    public record CompanyDriveCreateRequest(
        @NotBlank(message = "Company name is required") String companyName,
        @NotBlank(message = "Role is required") String role,
        String tier,
        @NotNull(message = "Package LPA is required") Double packageLpa,
        Double minCgpa,
        Double minTenthPercentage,
        Double minTwelfthPercentage,
        Integer maxActiveBacklogs,
        Integer maxHistoryBacklogs,
        String eligibleBranches,
        String requiredSkills,
        String driveDate,
        String registrationDeadline,
        String status
    ) {}

    public record CompanyDriveUpdateRequest(
        String companyName,
        String role,
        String tier,
        Double packageLpa,
        Double minCgpa,
        Double minTenthPercentage,
        Double minTwelfthPercentage,
        Integer maxActiveBacklogs,
        Integer maxHistoryBacklogs,
        String eligibleBranches,
        String requiredSkills,
        String driveDate,
        String registrationDeadline,
        String status
    ) {}

    public record CompanyDriveResponse(
        Long id,
        String companyName,
        String role,
        String tier,
        Double packageLpa,
        Double minCgpa,
        Double minTenthPercentage,
        Double minTwelfthPercentage,
        Integer maxActiveBacklogs,
        Integer maxHistoryBacklogs,
        String eligibleBranches,
        String requiredSkills,
        String driveDate,
        String registrationDeadline,
        String status
    ) {}
}
