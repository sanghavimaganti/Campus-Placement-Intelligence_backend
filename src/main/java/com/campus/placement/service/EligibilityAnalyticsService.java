package com.campus.placement.service;

import com.campus.placement.dto.AnalyticsDtos.*;
import com.campus.placement.dto.EligibilityDtos.*;
import com.campus.placement.dto.StudentDtos.StudentResponse;
import com.campus.placement.entity.CompanyDrive;
import com.campus.placement.entity.DriveApplication;
import com.campus.placement.entity.Student;
import com.campus.placement.exception.ApiException;
import com.campus.placement.repository.CompanyDriveRepository;
import com.campus.placement.repository.DriveApplicationRepository;
import com.campus.placement.repository.StudentRepository;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class EligibilityAnalyticsService {

    private final StudentRepository studentRepository;
    private final CompanyDriveRepository companyDriveRepository;
    private final DriveApplicationRepository applicationRepository;

    public EligibilityAnalyticsService(
        StudentRepository studentRepository,
        CompanyDriveRepository companyDriveRepository,
        DriveApplicationRepository applicationRepository
    ) {
        this.studentRepository = studentRepository;
        this.companyDriveRepository = companyDriveRepository;
        this.applicationRepository = applicationRepository;
    }

    public record EligibilityEvaluation(
        boolean isEligible,
        List<String> reasons,
        double skillMatchPercentage,
        List<String> matchedSkills,
        List<String> missingSkills
    ) {}

    public record ResolvedCriteria(
        double minCgpa,
        double minTenthPercentage,
        double minTwelfthPercentage,
        int maxActiveBacklogs,
        int maxHistoryBacklogs,
        List<String> eligibleBranches,
        List<String> requiredSkills,
        String genderFilter,
        String companyName,
        String role,
        Double packageLpa
    ) {}

    public double calculateReadinessScore(Student s) {
        return calculateReadinessScoreFromValues(
            s.getCgpa() != null ? s.getCgpa() : 0.0,
            s.getTenthPercentage() != null ? s.getTenthPercentage() : 0.0,
            s.getTwelfthPercentage() != null ? s.getTwelfthPercentage() : 0.0,
            s.getActiveBacklogs() != null ? s.getActiveBacklogs() : 0,
            s.getHistoryOfBacklogs() != null ? s.getHistoryOfBacklogs() : 0,
            s.getProjectsCount() != null ? s.getProjectsCount() : 0,
            s.getInternshipsCount() != null ? s.getInternshipsCount() : 0,
            s.getCertificationsCount() != null ? s.getCertificationsCount() : 0
        );
    }

    public double calculateReadinessScoreFromValues(
        double cgpa,
        double tenth,
        double twelfth,
        int activeBacklogs,
        int historyBacklogs,
        int projects,
        int internships,
        int certifications
    ) {
        double cgpaScore = (Math.min(Math.max(cgpa, 0.0), 10.0) / 10.0) * 35.0;
        double schoolAvg = (tenth + twelfth) / 2.0;
        double schoolScore = (Math.min(Math.max(schoolAvg, 0.0), 100.0) / 100.0) * 15.0;
        double projectScore = Math.min(Math.max(projects, 0), 3) * 5.0;
        double internshipScore = Math.min(Math.max(internships, 0), 2) * 10.0;
        double certScore = Math.min(Math.max(certifications, 0), 3) * 5.0;

        double total = cgpaScore + schoolScore + projectScore + internshipScore + certScore;
        double penalty = (Math.max(activeBacklogs, 0) * 15.0) + (Math.max(historyBacklogs, 0) * 5.0);
        double finalScore = Math.max(0.0, Math.min(100.0, total - penalty));
        return round1(finalScore);
    }

    public List<String> parseCsvTokens(String raw) {
        if (raw == null || raw.isBlank()) {
            return List.of();
        }
        return Arrays.stream(raw.split(","))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .collect(Collectors.toList());
    }

    public EligibilityEvaluation evaluateStudent(
        Student student,
        double minCgpa,
        double minTenth,
        double minTwelfth,
        int maxActiveBacklogs,
        int maxHistoryBacklogs,
        List<String> eligibleBranches,
        List<String> requiredSkills,
        String genderFilter
    ) {
        List<String> reasons = new ArrayList<>();

        double cgpa = student.getCgpa() != null ? student.getCgpa() : 0.0;
        double tenth = student.getTenthPercentage() != null ? student.getTenthPercentage() : 0.0;
        double twelfth = student.getTwelfthPercentage() != null ? student.getTwelfthPercentage() : 0.0;
        int activeBacklogs = student.getActiveBacklogs() != null ? student.getActiveBacklogs() : 0;
        int historyBacklogs = student.getHistoryOfBacklogs() != null ? student.getHistoryOfBacklogs() : 0;
        String dept = student.getDepartment() != null ? student.getDepartment().trim() : "";
        String gender = student.getGender() != null ? student.getGender().trim() : "";

        if (cgpa < minCgpa) {
            reasons.add(String.format(Locale.US, "CGPA (%.2f) is below minimum requirement (%.2f)", cgpa, minCgpa));
        }
        if (tenth < minTenth) {
            reasons.add(String.format(Locale.US, "10th Grade (%.1f%%) is below minimum requirement (%.1f%%)", tenth, minTenth));
        }
        if (twelfth < minTwelfth) {
            reasons.add(String.format(Locale.US, "12th Grade (%.1f%%) is below minimum requirement (%.1f%%)", twelfth, minTwelfth));
        }
        if (activeBacklogs > maxActiveBacklogs) {
            reasons.add(String.format("Active backlogs (%d) exceeds maximum allowed (%d)", activeBacklogs, maxActiveBacklogs));
        }
        if (historyBacklogs > maxHistoryBacklogs) {
            reasons.add(String.format("Historical backlogs (%d) exceeds maximum allowed (%d)", historyBacklogs, maxHistoryBacklogs));
        }

        if (eligibleBranches != null && !eligibleBranches.isEmpty()) {
            List<String> normalized = eligibleBranches.stream()
                .map(b -> b.trim().toUpperCase(Locale.ROOT))
                .filter(b -> !b.isEmpty())
                .toList();
            if (!normalized.isEmpty() && !normalized.contains(dept.toUpperCase(Locale.ROOT))) {
                reasons.add("Department '" + dept + "' is not in eligible branches (" + String.join(", ", normalized) + ")");
            }
        }

        if (genderFilter != null && !genderFilter.isBlank() && !"All".equalsIgnoreCase(genderFilter.trim())) {
            if (!gender.equalsIgnoreCase(genderFilter.trim())) {
                reasons.add("Drive restricted to " + genderFilter + " candidates");
            }
        }

        List<String> studentSkills = parseCsvTokens(student.getSkills()).stream()
            .map(s -> s.toLowerCase(Locale.ROOT))
            .toList();
        List<String> matchedSkills = new ArrayList<>();
        List<String> missingSkills = new ArrayList<>();
        double skillMatchPct = 100.0;

        if (requiredSkills != null && !requiredSkills.isEmpty()) {
            List<String> reqClean = requiredSkills.stream()
                .map(s -> s.trim().toLowerCase(Locale.ROOT))
                .filter(s -> !s.isEmpty())
                .toList();
            if (!reqClean.isEmpty()) {
                for (String req : reqClean) {
                    boolean found = studentSkills.stream().anyMatch(s -> s.contains(req) || req.contains(s));
                    String label = capitalizeWords(req);
                    if (found) {
                        matchedSkills.add(label);
                    } else {
                        missingSkills.add(label);
                    }
                }
                double ratio = (double) matchedSkills.size() / reqClean.size();
                skillMatchPct = round1(ratio * 100.0);
                if (ratio < 0.5) {
                    reasons.add(String.format(
                        Locale.US,
                        "Skill match is only %.1f%% (Missing: %s)",
                        skillMatchPct,
                        String.join(", ", missingSkills)
                    ));
                }
            }
        }

        return new EligibilityEvaluation(reasons.isEmpty(), reasons, skillMatchPct, matchedSkills, missingSkills);
    }

    public EligibilityEvaluation evaluateStudentAgainstDrive(Student student, CompanyDrive drive) {
        return evaluateStudent(
            student,
            drive.getMinCgpa() != null ? drive.getMinCgpa() : 0.0,
            drive.getMinTenthPercentage() != null ? drive.getMinTenthPercentage() : 0.0,
            drive.getMinTwelfthPercentage() != null ? drive.getMinTwelfthPercentage() : 0.0,
            drive.getMaxActiveBacklogs() != null ? drive.getMaxActiveBacklogs() : 0,
            drive.getMaxHistoryBacklogs() != null ? drive.getMaxHistoryBacklogs() : 1,
            parseCsvTokens(drive.getEligibleBranches()),
            parseCsvTokens(drive.getRequiredSkills()),
            "All"
        );
    }

    public ResolvedCriteria resolveCriteria(EligibilityFilterRequest req) {
        double minCgpa = req.minCgpa() != null ? req.minCgpa() : 0.0;
        double minTenth = req.minTenthPercentage() != null ? req.minTenthPercentage() : 0.0;
        double minTwelfth = req.minTwelfthPercentage() != null ? req.minTwelfthPercentage() : 0.0;
        int maxActive = req.maxActiveBacklogs() != null ? req.maxActiveBacklogs() : 10;
        int maxHistory = req.maxHistoryBacklogs() != null ? req.maxHistoryBacklogs() : 10;
        List<String> branches = req.eligibleBranches() != null ? req.eligibleBranches() : List.of();
        List<String> skills = req.requiredSkills() != null ? req.requiredSkills() : List.of();
        String gender = req.genderFilter() != null && !req.genderFilter().isBlank() ? req.genderFilter() : "All";
        String companyName = "Custom Filter";
        String role = null;
        Double packageLpa = null;

        if (req.companyId() != null) {
            Optional<CompanyDrive> compOpt = companyDriveRepository.findById(req.companyId());
            if (compOpt.isPresent()) {
                CompanyDrive c = compOpt.get();
                companyName = c.getCompanyName();
                role = c.getRole();
                packageLpa = c.getPackageLpa();
                if (req.minCgpa() == null) minCgpa = c.getMinCgpa();
                if (req.minTenthPercentage() == null) minTenth = c.getMinTenthPercentage();
                if (req.minTwelfthPercentage() == null) minTwelfth = c.getMinTwelfthPercentage();
                if (req.maxActiveBacklogs() == null) maxActive = c.getMaxActiveBacklogs();
                if (req.maxHistoryBacklogs() == null) maxHistory = c.getMaxHistoryBacklogs();
                if (branches.isEmpty()) branches = parseCsvTokens(c.getEligibleBranches());
                if (skills.isEmpty()) skills = parseCsvTokens(c.getRequiredSkills());
            }
        }

        return new ResolvedCriteria(
            minCgpa, minTenth, minTwelfth, maxActive, maxHistory,
            branches, skills, gender, companyName, role, packageLpa
        );
    }

    public EligibilityResultResponse evaluatePool(EligibilityFilterRequest req) {
        ResolvedCriteria criteria = resolveCriteria(req);
        List<Student> students = studentRepository.findAll();

        List<EvaluatedCandidate> candidates = new ArrayList<>(students.size());
        int eligibleCount = 0;

        for (Student s : students) {
            double readiness = calculateReadinessScore(s);
            EligibilityEvaluation eval = evaluateStudent(
                s,
                criteria.minCgpa(),
                criteria.minTenthPercentage(),
                criteria.minTwelfthPercentage(),
                criteria.maxActiveBacklogs(),
                criteria.maxHistoryBacklogs(),
                criteria.eligibleBranches(),
                criteria.requiredSkills(),
                criteria.genderFilter()
            );
            if (eval.isEligible()) {
                eligibleCount++;
            }
            candidates.add(new EvaluatedCandidate(
                toStudentResponse(s, readiness),
                eval.isEligible(),
                eval.reasons(),
                readiness,
                eval.skillMatchPercentage(),
                eval.matchedSkills(),
                eval.missingSkills()
            ));
        }

        candidates.sort(
            Comparator.comparing((EvaluatedCandidate c) -> c.isEligible() ? 1 : 0)
                .thenComparing(c -> c.student().cgpa() != null ? c.student().cgpa() : 0.0)
                .reversed()
        );

        int total = students.size();
        double rate = total > 0 ? round1((eligibleCount * 100.0) / total) : 0.0;

        Map<String, Object> criteriaMap = new LinkedHashMap<>();
        criteriaMap.put("min_cgpa", criteria.minCgpa());
        criteriaMap.put("min_tenth_percentage", criteria.minTenthPercentage());
        criteriaMap.put("min_twelfth_percentage", criteria.minTwelfthPercentage());
        criteriaMap.put("max_active_backlogs", criteria.maxActiveBacklogs());
        criteriaMap.put("max_history_backlogs", criteria.maxHistoryBacklogs());
        criteriaMap.put("eligible_branches", criteria.eligibleBranches());
        criteriaMap.put("required_skills", criteria.requiredSkills());
        criteriaMap.put("gender_filter", criteria.genderFilter());
        criteriaMap.put("company_name", criteria.companyName());
        if (criteria.role() != null) criteriaMap.put("role", criteria.role());
        if (criteria.packageLpa() != null) criteriaMap.put("package_lpa", criteria.packageLpa());

        return new EligibilityResultResponse(
            total,
            eligibleCount,
            total - eligibleCount,
            rate,
            criteriaMap,
            candidates
        );
    }

    public SkillGapResponse checkSkillGap(SkillGapRequest req) {
        Student student = studentRepository.findById(req.studentId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));
        CompanyDrive company = companyDriveRepository.findById(req.companyId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Company drive not found"));

        EligibilityEvaluation eval = evaluateStudentAgainstDrive(student, company);
        double readiness = calculateReadinessScore(student);

        List<String> recommendations = new ArrayList<>();
        if (!eval.missingSkills().isEmpty()) {
            recommendations.add("Focus on mastering the required skills: " + String.join(", ", eval.missingSkills()) + " through hands-on projects.");
        }
        if (student.getActiveBacklogs() != null && student.getActiveBacklogs() > 0) {
            recommendations.add("Clear active backlogs immediately as " + company.getCompanyName() + " allows at most " + company.getMaxActiveBacklogs() + " active backlogs.");
        }
        if (student.getCgpa() < company.getMinCgpa()) {
            recommendations.add(String.format(Locale.US, "Target semester exams to raise CGPA above %.2f (Current: %.2f).", company.getMinCgpa(), student.getCgpa()));
        }
        if ((student.getProjectsCount() != null ? student.getProjectsCount() : 0) < 2) {
            recommendations.add("Build at least 2 real-world portfolio projects aligning with " + company.getRole() + ".");
        }
        if ((student.getInternshipsCount() != null ? student.getInternshipsCount() : 0) == 0) {
            recommendations.add("Pursue industrial internships or open-source contributions to boost profile.");
        }
        if (recommendations.isEmpty()) {
            recommendations.add("Candidate strongly meets all academic and skill requirements. Ready for mock interviews!");
        }

        return new SkillGapResponse(
            student.getName(),
            student.getDepartment(),
            company.getCompanyName(),
            company.getRole(),
            eval.isEligible(),
            eval.reasons(),
            eval.skillMatchPercentage(),
            eval.matchedSkills(),
            eval.missingSkills(),
            recommendations,
            readiness
        );
    }

    public WhatIfResponse simulateWhatIf(WhatIfRequest req) {
        Student student = studentRepository.findById(req.studentId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));
        List<CompanyDrive> companies = companyDriveRepository.findAllByOrderByPackageLpaDesc();

        double baselineScore = calculateReadinessScore(student);
        List<String> baselineEligible = new ArrayList<>();
        for (CompanyDrive c : companies) {
            if (evaluateStudentAgainstDrive(student, c).isEligible()) {
                baselineEligible.add(c.getCompanyName());
            }
        }

        Student sim = new Student();
        sim.setCgpa(req.simulatedCgpa() != null ? req.simulatedCgpa() : student.getCgpa());
        sim.setTenthPercentage(student.getTenthPercentage());
        sim.setTwelfthPercentage(student.getTwelfthPercentage());
        sim.setActiveBacklogs(req.simulatedActiveBacklogs() != null ? req.simulatedActiveBacklogs() : student.getActiveBacklogs());
        sim.setHistoryOfBacklogs(student.getHistoryOfBacklogs());
        sim.setDepartment(student.getDepartment());
        sim.setGender(student.getGender());
        sim.setProjectsCount((student.getProjectsCount() != null ? student.getProjectsCount() : 0) + (req.additionalProjects() != null ? req.additionalProjects() : 0));
        sim.setInternshipsCount((student.getInternshipsCount() != null ? student.getInternshipsCount() : 0) + (req.additionalInternships() != null ? req.additionalInternships() : 0));
        sim.setCertificationsCount(student.getCertificationsCount());

        Set<String> mergedSkills = new LinkedHashSet<>(parseCsvTokens(student.getSkills()));
        if (req.additionalSkills() != null) {
            req.additionalSkills().stream().map(String::trim).filter(s -> !s.isEmpty()).forEach(mergedSkills::add);
        }
        sim.setSkills(String.join(", ", mergedSkills));

        double simulatedScore = calculateReadinessScore(sim);
        double scoreDelta = round1(simulatedScore - baselineScore);

        List<String> simulatedEligible = new ArrayList<>();
        for (CompanyDrive c : companies) {
            if (evaluateStudentAgainstDrive(sim, c).isEligible()) {
                simulatedEligible.add(c.getCompanyName());
            }
        }

        List<String> unlocked = simulatedEligible.stream()
            .filter(c -> !baselineEligible.contains(c))
            .toList();

        List<String> insights = new ArrayList<>();
        if (scoreDelta > 0) {
            insights.add(String.format(Locale.US, "Your simulated profile raises your Placement Readiness Score by +%.1f points (%.1f -> %.1f).", scoreDelta, baselineScore, simulatedScore));
        }
        if (!unlocked.isEmpty()) {
            insights.add("Unlocks eligibility for " + unlocked.size() + " new company drive(s): " + String.join(", ", unlocked) + "!");
        }
        if (req.simulatedActiveBacklogs() != null && req.simulatedActiveBacklogs() == 0 && student.getActiveBacklogs() > 0) {
            insights.add("Clearing all active backlogs removes strict corporate disqualifications across Super Dream & Dream recruiters.");
        }
        if (req.additionalSkills() != null && !req.additionalSkills().isEmpty()) {
            insights.add("Adding competency in " + String.join(", ", req.additionalSkills()) + " directly satisfies mandatory technical screening requirements.");
        }
        if (insights.isEmpty()) {
            insights.add("Profile remains on track. Continue enhancing portfolio projects and competitive problem solving.");
        }

        return new WhatIfResponse(
            baselineScore,
            simulatedScore,
            scoreDelta,
            baselineEligible.size(),
            simulatedEligible.size(),
            unlocked,
            insights
        );
    }

    @Cacheable("analyticsSummary")
    public AnalyticsSummaryResponse generateAnalyticsSummary() {
        List<Student> students = studentRepository.findAll();
        List<CompanyDrive> companies = companyDriveRepository.findAllByOrderByPackageLpaDesc();
        List<DriveApplication> applications = applicationRepository.findAll();

        int superDream = (int) companies.stream().filter(c -> "Super Dream".equalsIgnoreCase(c.getTier())).count();
        int dream = (int) companies.stream().filter(c -> "Dream".equalsIgnoreCase(c.getTier())).count();
        int core = companies.size() - superDream - dream;
        CompanyStats companyStats = new CompanyStats(companies.size(), superDream, dream, core);

        if (students.isEmpty()) {
            return new AnalyticsSummaryResponse(
                0, 0, 0, 0.0, 0.0, 0.0, 0.0, 0.0,
                List.of(), List.of(), List.of(), List.of(),
                companyStats, List.of(), List.of(), List.of()
            );
        }

        Map<Long, Double> readinessById = new HashMap<>();
        for (Student s : students) {
            readinessById.put(s.getId(), calculateReadinessScore(s));
        }

        int total = students.size();
        List<Student> placedList = students.stream()
            .filter(s -> "Placed".equalsIgnoreCase(s.getPlacementStatus()) || "Dream Placed".equalsIgnoreCase(s.getPlacementStatus()))
            .toList();
        int placedCount = placedList.size();
        int unplacedCount = total - placedCount;
        double placementRate = round1((placedCount * 100.0) / total);

        double avgCgpa = round2(students.stream().mapToDouble(s -> s.getCgpa() != null ? s.getCgpa() : 0.0).average().orElse(0.0));
        double avgReadiness = round1(readinessById.values().stream().mapToDouble(Double::doubleValue).average().orElse(0.0));

        List<Double> ctcValues = placedList.stream()
            .map(Student::getPackageLpa)
            .filter(Objects::nonNull)
            .filter(p -> p > 0)
            .toList();
        double avgCtc = ctcValues.isEmpty() ? 0.0 : round2(ctcValues.stream().mapToDouble(Double::doubleValue).average().orElse(0.0));
        double highestCtc = ctcValues.isEmpty() ? 0.0 : round2(ctcValues.stream().mapToDouble(Double::doubleValue).max().orElse(0.0));

        // Department stats
        Map<String, List<Student>> byDept = students.stream()
            .collect(Collectors.groupingBy(s -> s.getDepartment() != null ? s.getDepartment().trim().toUpperCase(Locale.ROOT) : "OTHER"));

        List<DepartmentStat> deptStats = byDept.entrySet().stream()
            .sorted(Map.Entry.comparingByKey())
            .map(entry -> {
                List<Student> grp = entry.getValue();
                int dTotal = grp.size();
                int dPlaced = (int) grp.stream()
                    .filter(s -> "Placed".equalsIgnoreCase(s.getPlacementStatus()) || "Dream Placed".equalsIgnoreCase(s.getPlacementStatus()))
                    .count();
                double dRate = dTotal > 0 ? round1((dPlaced * 100.0) / dTotal) : 0.0;
                double dCgpa = round2(grp.stream().mapToDouble(s -> s.getCgpa() != null ? s.getCgpa() : 0.0).average().orElse(0.0));
                double dReady = round1(grp.stream().mapToDouble(s -> readinessById.getOrDefault(s.getId(), 0.0)).average().orElse(0.0));
                return new DepartmentStat(entry.getKey(), dTotal, dPlaced, dTotal - dPlaced, dRate, dCgpa, dReady);
            })
            .toList();

        // CGPA distribution
        int b1 = 0, b2 = 0, b3 = 0, b4 = 0, b5 = 0;
        for (Student s : students) {
            double c = s.getCgpa() != null ? s.getCgpa() : 0.0;
            if (c <= 6.0) b1++;
            else if (c <= 7.0) b2++;
            else if (c <= 8.0) b3++;
            else if (c <= 9.0) b4++;
            else b5++;
        }
        List<CgpaBucket> cgpaDist = List.of(
            new CgpaBucket("< 6.0", b1),
            new CgpaBucket("6.0 - 7.0", b2),
            new CgpaBucket("7.0 - 8.0", b3),
            new CgpaBucket("8.0 - 9.0", b4),
            new CgpaBucket("9.0 - 10.0", b5)
        );

        // Backlog distribution
        int bl0 = 0, bl1 = 0, bl2 = 0, bl3 = 0;
        for (Student s : students) {
            int ab = s.getActiveBacklogs() != null ? s.getActiveBacklogs() : 0;
            if (ab == 0) bl0++;
            else if (ab == 1) bl1++;
            else if (ab == 2) bl2++;
            else bl3++;
        }
        List<BacklogBucket> backlogDist = List.of(
            new BacklogBucket("0 Backlogs", bl0),
            new BacklogBucket("1 Backlog", bl1),
            new BacklogBucket("2 Backlogs", bl2),
            new BacklogBucket("3+ Backlogs", bl3)
        );

        // Top 10 skills
        Map<String, Integer> skillFreq = new HashMap<>();
        for (Student s : students) {
            for (String token : parseCsvTokens(s.getSkills())) {
                String norm = capitalizeWords(token);
                skillFreq.merge(norm, 1, Integer::sum);
            }
        }
        List<SkillCount> topSkills = skillFreq.entrySet().stream()
            .sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
            .limit(10)
            .map(e -> new SkillCount(e.getKey(), e.getValue()))
            .toList();

        // Tier breakdown of placed students
        int dreamPlaced = (int) students.stream().filter(s -> "Dream Placed".equalsIgnoreCase(s.getPlacementStatus())).count();
        int regularPlaced = (int) students.stream().filter(s -> "Placed".equalsIgnoreCase(s.getPlacementStatus())).count();
        List<TierPlacementStat> tierBreakdown = List.of(
            new TierPlacementStat("Dream Placed", dreamPlaced),
            new TierPlacementStat("Regular Placed", regularPlaced),
            new TierPlacementStat("Unplaced", unplacedCount)
        );

        // Top recruiters
        Map<Long, List<DriveApplication>> appsByCompany = applications.stream()
            .collect(Collectors.groupingBy(DriveApplication::getCompanyDriveId));
        List<RecruiterStat> topRecruiters = companies.stream()
            .limit(6)
            .map(c -> {
                List<DriveApplication> cApps = appsByCompany.getOrDefault(c.getId(), List.of());
                int sel = (int) cApps.stream().filter(a -> "Selected".equalsIgnoreCase(a.getStatus())).count();
                return new RecruiterStat(c.getCompanyName(), c.getRole(), c.getTier(), c.getPackageLpa(), cApps.size(), sel);
            })
            .toList();

        // Readiness leaderboard (Top 10)
        List<LeaderboardEntry> leaderboard = students.stream()
            .sorted(Comparator.comparingDouble((Student s) -> readinessById.getOrDefault(s.getId(), 0.0)).reversed()
                .thenComparing(Comparator.comparingDouble((Student s) -> s.getCgpa() != null ? s.getCgpa() : 0.0).reversed()))
            .limit(10)
            .map(s -> new LeaderboardEntry(
                s.getId(),
                s.getRollNumber(),
                s.getName(),
                s.getDepartment(),
                s.getCgpa(),
                readinessById.getOrDefault(s.getId(), 0.0),
                s.getPlacementStatus()
            ))
            .toList();

        return new AnalyticsSummaryResponse(
            total, placedCount, unplacedCount, placementRate,
            avgCgpa, avgCtc, highestCtc, avgReadiness,
            deptStats, cgpaDist, backlogDist, topSkills,
            companyStats, tierBreakdown, topRecruiters, leaderboard
        );
    }

    public StudentInsightsResponse getStudentInsights(Long studentId) {
        Student student = studentRepository.findById(studentId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));
        List<Student> allStudents = studentRepository.findAll();
        List<CompanyDrive> companies = companyDriveRepository.findAllByOrderByPackageLpaDesc();

        double readiness = calculateReadinessScore(student);
        List<Double> scores = allStudents.stream()
            .map(this::calculateReadinessScore)
            .sorted(Comparator.reverseOrder())
            .toList();

        int rank = 1;
        for (double sc : scores) {
            if (sc > readiness) rank++;
            else break;
        }
        double percentile = allStudents.size() > 1
            ? round1(((allStudents.size() - rank) * 100.0) / (allStudents.size() - 1))
            : 100.0;

        double cgpaPts = round1((Math.min(Math.max(student.getCgpa(), 0.0), 10.0) / 10.0) * 35.0);
        double schoolAvg = (student.getTenthPercentage() + student.getTwelfthPercentage()) / 2.0;
        double schoolPts = round1((Math.min(Math.max(schoolAvg, 0.0), 100.0) / 100.0) * 15.0);
        double projPts = Math.min(student.getProjectsCount() != null ? student.getProjectsCount() : 0, 3) * 5.0;
        double internPts = Math.min(student.getInternshipsCount() != null ? student.getInternshipsCount() : 0, 2) * 10.0;
        double certPts = Math.min(student.getCertificationsCount() != null ? student.getCertificationsCount() : 0, 3) * 5.0;

        List<ReadinessPillar> pillars = List.of(
            new ReadinessPillar("CGPA Weightage", cgpaPts, 35.0, student.getCgpa() >= 8.5 ? "Strong academic standing" : "Target 8.5+ CGPA for Super Dream drives"),
            new ReadinessPillar("10th & 12th Foundation", schoolPts, 15.0, "High school consistency"),
            new ReadinessPillar("Portfolio Projects", projPts, 15.0, projPts < 15 ? "Build up to 3 impactful projects (+5 pts each)" : "Max project score achieved"),
            new ReadinessPillar("Internships", internPts, 20.0, internPts < 20 ? "Complete 2 internships for full 20 pts" : "Max internship score achieved"),
            new ReadinessPillar("Certifications", certPts, 15.0, certPts < 15 ? "Earn verified cloud/tech certs (+5 pts each)" : "Max certification score achieved")
        );

        List<RecommendedDrive> recommended = companies.stream()
            .map(c -> {
                EligibilityEvaluation eval = evaluateStudentAgainstDrive(student, c);
                return new RecommendedDrive(
                    c.getId(),
                    c.getCompanyName(),
                    c.getRole(),
                    c.getTier(),
                    c.getPackageLpa(),
                    eval.isEligible(),
                    eval.skillMatchPercentage(),
                    eval.missingSkills()
                );
            })
            .sorted(Comparator.comparing((RecommendedDrive r) -> r.isEligible() ? 1 : 0)
                .thenComparingDouble(RecommendedDrive::skillMatchPercentage)
                .thenComparingDouble(RecommendedDrive::packageLpa)
                .reversed())
            .toList();

        return new StudentInsightsResponse(
            student.getId(),
            student.getName(),
            readiness,
            rank,
            allStudents.size(),
            percentile,
            pillars,
            recommended
        );
    }

    public StudentResponse toStudentResponse(Student s, double readiness) {
        return new StudentResponse(
            s.getId(),
            s.getRollNumber(),
            s.getName(),
            s.getEmail(),
            s.getGender(),
            s.getDepartment(),
            s.getCgpa(),
            s.getTenthPercentage(),
            s.getTwelfthPercentage(),
            s.getActiveBacklogs(),
            s.getHistoryOfBacklogs(),
            s.getSkills(),
            s.getProjectsCount(),
            s.getInternshipsCount(),
            s.getCertificationsCount(),
            s.getPlacementStatus(),
            s.getPlacedCompany(),
            s.getPackageLpa(),
            readiness
        );
    }

    public String capitalizeWords(String input) {
        if (input == null || input.isBlank()) return "";
        String[] parts = input.trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            String p = parts[i];
            if (!p.isEmpty()) {
                sb.append(Character.toUpperCase(p.charAt(0)));
                if (p.length() > 1) sb.append(p.substring(1).toLowerCase(Locale.ROOT));
            }
            if (i < parts.length - 1) sb.append(' ');
        }
        return sb.toString();
    }

    private double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
