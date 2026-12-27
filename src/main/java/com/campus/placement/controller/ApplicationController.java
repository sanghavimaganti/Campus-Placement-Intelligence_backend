package com.campus.placement.controller;

import com.campus.placement.dto.ApplicationDtos.*;
import com.campus.placement.entity.CompanyDrive;
import com.campus.placement.entity.DriveApplication;
import com.campus.placement.entity.Student;
import com.campus.placement.exception.ApiException;
import com.campus.placement.repository.CompanyDriveRepository;
import com.campus.placement.repository.DriveApplicationRepository;
import com.campus.placement.repository.StudentRepository;
import com.campus.placement.service.EligibilityAnalyticsService;
import com.campus.placement.service.EligibilityAnalyticsService.EligibilityEvaluation;
import jakarta.validation.Valid;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final Set<String> VALID_STATUSES = Set.of(
        "Applied", "Shortlisted", "Interview Scheduled", "Selected", "Rejected"
    );

    private final DriveApplicationRepository applicationRepository;
    private final StudentRepository studentRepository;
    private final CompanyDriveRepository companyRepository;
    private final EligibilityAnalyticsService analyticsService;

    public ApplicationController(
        DriveApplicationRepository applicationRepository,
        StudentRepository studentRepository,
        CompanyDriveRepository companyRepository,
        EligibilityAnalyticsService analyticsService
    ) {
        this.applicationRepository = applicationRepository;
        this.studentRepository = studentRepository;
        this.companyRepository = companyRepository;
        this.analyticsService = analyticsService;
    }

    @PostMapping("/apply")
    @ResponseStatus(HttpStatus.CREATED)
    @CacheEvict(value = "analyticsSummary", allEntries = true)
    public ApplicationResponse applyToCompanyDrive(@Valid @RequestBody ApplicationCreateRequest req) {
        Student student = studentRepository.findById(req.studentId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));
        CompanyDrive company = companyRepository.findById(req.companyDriveId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Company drive not found"));

        if (applicationRepository.findByStudentIdAndCompanyDriveId(req.studentId(), req.companyDriveId()).isPresent()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "You have already applied for this company drive.");
        }

        EligibilityEvaluation eval = analyticsService.evaluateStudentAgainstDrive(student, company);
        if (!eval.isEligible()) {
            throw new ApiException(
                HttpStatus.BAD_REQUEST,
                "Candidate ineligible for " + company.getCompanyName() + ": " + String.join("; ", eval.reasons())
            );
        }

        DriveApplication app = new DriveApplication();
        app.setStudentId(req.studentId());
        app.setCompanyDriveId(req.companyDriveId());
        app.setStatus("Applied");
        app.setNotes("Submitted via Campus Placement Portal");
        app.setAppliedAt(LocalDateTime.now());
        app.setUpdatedAt(LocalDateTime.now());
        app = applicationRepository.save(app);

        return toResponse(app, company);
    }

    @GetMapping("/student/{studentId}")
    public List<ApplicationResponse> getStudentApplications(@PathVariable Long studentId) {
        List<DriveApplication> apps = applicationRepository.findByStudentIdOrderByAppliedAtDesc(studentId);
        List<ApplicationResponse> result = new ArrayList<>();
        for (DriveApplication a : apps) {
            companyRepository.findById(a.getCompanyDriveId()).ifPresent(c -> result.add(toResponse(a, c)));
        }
        return result;
    }

    @GetMapping("/company/{companyId}")
    public CompanyApplicantsResponse getCompanyApplicants(@PathVariable Long companyId) {
        CompanyDrive comp = companyRepository.findById(companyId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Company drive not found"));

        List<DriveApplication> apps = applicationRepository.findByCompanyDriveIdOrderByAppliedAtDesc(companyId);
        List<ApplicantItem> items = new ArrayList<>();
        for (DriveApplication a : apps) {
            studentRepository.findById(a.getStudentId()).ifPresent(s -> items.add(new ApplicantItem(
                a.getId(),
                s.getId(),
                s.getRollNumber(),
                s.getName(),
                s.getDepartment(),
                s.getCgpa(),
                s.getActiveBacklogs(),
                s.getSkills(),
                analyticsService.calculateReadinessScore(s),
                a.getStatus(),
                a.getNotes(),
                a.getAppliedAt() != null ? a.getAppliedAt().format(FMT) : ""
            )));
        }

        return new CompanyApplicantsResponse(
            comp.getCompanyName(),
            comp.getRole(),
            items.size(),
            items
        );
    }

    @RequestMapping(value = "/{applicationId}/status", method = {RequestMethod.PATCH, RequestMethod.PUT})
    @CacheEvict(value = "analyticsSummary", allEntries = true)
    public ApplicationResponse updateApplicationStatus(
        @PathVariable Long applicationId,
        @Valid @RequestBody ApplicationStatusUpdateRequest req
    ) {
        String newStatus = req.status().trim();
        if (!VALID_STATUSES.contains(newStatus)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid status. Allowed: " + String.join(", ", VALID_STATUSES));
        }

        DriveApplication app = applicationRepository.findById(applicationId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Application not found"));
        CompanyDrive comp = companyRepository.findById(app.getCompanyDriveId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Company drive not found"));

        app.setStatus(newStatus);
        if (req.notes() != null) {
            app.setNotes(req.notes().trim());
        }
        app.setUpdatedAt(LocalDateTime.now());
        app = applicationRepository.save(app);

        if ("Selected".equalsIgnoreCase(newStatus)) {
            studentRepository.findById(app.getStudentId()).ifPresent(student -> {
                boolean isSuperDream = "Super Dream".equalsIgnoreCase(comp.getTier()) || comp.getPackageLpa() >= 15.0;
                student.setPlacementStatus(isSuperDream ? "Dream Placed" : "Placed");
                student.setPlacedCompany(comp.getCompanyName());
                student.setPackageLpa(comp.getPackageLpa());
                studentRepository.save(student);
            });
        }

        return toResponse(app, comp);
    }

    @DeleteMapping("/{applicationId}")
    @CacheEvict(value = "analyticsSummary", allEntries = true)
    public Map<String, String> withdrawApplication(@PathVariable Long applicationId) {
        DriveApplication app = applicationRepository.findById(applicationId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Application not found"));
        if (!"Applied".equalsIgnoreCase(app.getStatus())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only applications in 'Applied' status can be withdrawn.");
        }
        applicationRepository.delete(app);
        return Map.of("message", "Application withdrawn successfully");
    }

    private ApplicationResponse toResponse(DriveApplication a, CompanyDrive comp) {
        return new ApplicationResponse(
            a.getId(),
            a.getStudentId(),
            a.getCompanyDriveId(),
            comp.getCompanyName(),
            comp.getRole(),
            comp.getPackageLpa(),
            a.getStatus(),
            a.getNotes(),
            a.getAppliedAt() != null ? a.getAppliedAt().format(FMT) : "Recently",
            a.getUpdatedAt() != null ? a.getUpdatedAt().format(FMT) : "Recently"
        );
    }
}
