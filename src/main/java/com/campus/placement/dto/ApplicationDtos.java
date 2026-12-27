package com.campus.placement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public class ApplicationDtos {

    public record ApplicationCreateRequest(
        @NotNull Long studentId,
        @NotNull Long companyDriveId
    ) {}

    public record ApplicationStatusUpdateRequest(
        @NotBlank(message = "Status is required") String status,
        String notes
    ) {}

    public record ApplicationResponse(
        Long id,
        Long studentId,
        Long companyDriveId,
        String companyName,
        String role,
        Double packageLpa,
        String status,
        String notes,
        String appliedAt,
        String updatedAt
    ) {}

    public record ApplicantItem(
        Long applicationId,
        Long studentId,
        String rollNumber,
        String name,
        String department,
        Double cgpa,
        Integer activeBacklogs,
        String skills,
        Double readinessScore,
        String status,
        String notes,
        String appliedAt
    ) {}

    public record CompanyApplicantsResponse(
        String companyName,
        String role,
        int totalApplicants,
        List<ApplicantItem> applicants
    ) {}
}
