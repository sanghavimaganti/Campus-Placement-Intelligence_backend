package com.campus.placement.dto;

import java.util.List;

public class AnalyticsDtos {

    public record DepartmentStat(
        String department,
        int total,
        int placed,
        int unplaced,
        double placementRate,
        double averageCgpa,
        double averageReadiness
    ) {}

    public record CgpaBucket(String range, int count) {}

    public record BacklogBucket(String category, int count) {}

    public record SkillCount(String skill, int count) {}

    public record CompanyStats(
        int totalCompanies,
        int superDreamCount,
        int dreamCount,
        int coreCount
    ) {}

    public record TierPlacementStat(
        String tier,
        int count
    ) {}

    public record RecruiterStat(
        String companyName,
        String role,
        String tier,
        double packageLpa,
        int applicantsCount,
        int selectedCount
    ) {}

    public record LeaderboardEntry(
        Long studentId,
        String rollNumber,
        String name,
        String department,
        double cgpa,
        double readinessScore,
        String placementStatus
    ) {}

    public record AnalyticsSummaryResponse(
        int totalStudents,
        int placedStudents,
        int unplacedStudents,
        double placementRate,
        double averageCgpa,
        double averageCtcLpa,
        double highestCtcLpa,
        double averageReadinessScore,
        List<DepartmentStat> departmentStats,
        List<CgpaBucket> cgpaDistribution,
        List<BacklogBucket> backlogDistribution,
        List<SkillCount> topSkills,
        CompanyStats companyStats,
        List<TierPlacementStat> tierBreakdown,
        List<RecruiterStat> topRecruiters,
        List<LeaderboardEntry> readinessLeaderboard
    ) {}

    public record ReadinessPillar(
        String pillar,
        double score,
        double maxScore,
        String tip
    ) {}

    public record RecommendedDrive(
        Long driveId,
        String companyName,
        String role,
        String tier,
        double packageLpa,
        boolean isEligible,
        double skillMatchPercentage,
        List<String> missingSkills
    ) {}

    public record StudentInsightsResponse(
        Long studentId,
        String studentName,
        double readinessScore,
        int cohortRank,
        int totalStudents,
        double percentile,
        List<ReadinessPillar> pillars,
        List<RecommendedDrive> recommendedDrives
    ) {}
}
