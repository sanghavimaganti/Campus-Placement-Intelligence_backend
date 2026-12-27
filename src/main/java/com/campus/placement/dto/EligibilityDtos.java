package com.campus.placement.dto;

import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.Map;

public class EligibilityDtos {

    public record EligibilityFilterRequest(
        Long companyId,
        Double minCgpa,
        Double minTenthPercentage,
        Double minTwelfthPercentage,
        Integer maxActiveBacklogs,
        Integer maxHistoryBacklogs,
        List<String> eligibleBranches,
        List<String> requiredSkills,
        String genderFilter
    ) {}

    public record EvaluatedCandidate(
        StudentDtos.StudentResponse student,
        Boolean isEligible,
        List<String> reasons,
        Double readinessScore,
        Double skillMatchPercentage,
        List<String> matchedSkills,
        List<String> missingSkills
    ) {}

    public record EligibilityResultResponse(
        int totalStudents,
        int eligibleCount,
        int ineligibleCount,
        double eligibilityRatePercentage,
        Map<String, Object> criteriaUsed,
        List<EvaluatedCandidate> candidates
    ) {}

    public record SkillGapRequest(
        @NotNull Long studentId,
        @NotNull Long companyId
    ) {}

    public record SkillGapResponse(
        String studentName,
        String studentDepartment,
        String companyName,
        String companyRole,
        Boolean isEligibleAcademically,
        List<String> academicReasons,
        Double matchPercentage,
        List<String> matchedSkills,
        List<String> missingSkills,
        List<String> recommendations,
        Double readinessScore
    ) {}

    public record WhatIfRequest(
        @NotNull Long studentId,
        Double simulatedCgpa,
        Integer simulatedActiveBacklogs,
        List<String> additionalSkills,
        Integer additionalProjects,
        Integer additionalInternships
    ) {}

    public record WhatIfResponse(
        double baselineScore,
        double simulatedScore,
        double scoreDelta,
        int baselineEligibleCount,
        int simulatedEligibleCount,
        List<String> unlockedCompanies,
        List<String> insights
    ) {}
}
