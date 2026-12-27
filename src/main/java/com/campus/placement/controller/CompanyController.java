package com.campus.placement.controller;

import com.campus.placement.dto.CompanyDtos.*;
import com.campus.placement.entity.CompanyDrive;
import com.campus.placement.exception.ApiException;
import com.campus.placement.repository.CompanyDriveRepository;
import jakarta.validation.Valid;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/companies")
public class CompanyController {

    private final CompanyDriveRepository companyRepository;

    public CompanyController(CompanyDriveRepository companyRepository) {
        this.companyRepository = companyRepository;
    }

    @GetMapping
    public List<CompanyDriveResponse> getCompanies(
        @RequestParam(required = false) String status,
        @RequestParam(required = false) String tier
    ) {
        return companyRepository.findAllByOrderByPackageLpaDesc().stream()
            .filter(c -> status == null || status.isBlank() || "All".equalsIgnoreCase(status)
                || status.equalsIgnoreCase(c.getStatus()))
            .filter(c -> tier == null || tier.isBlank() || "All".equalsIgnoreCase(tier)
                || tier.equalsIgnoreCase(c.getTier()))
            .map(this::toResponse)
            .toList();
    }

    @GetMapping("/{companyId}")
    public CompanyDriveResponse getCompany(@PathVariable Long companyId) {
        CompanyDrive drive = companyRepository.findById(companyId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Company drive not found"));
        return toResponse(drive);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @CacheEvict(value = "analyticsSummary", allEntries = true)
    public CompanyDriveResponse createCompanyDrive(@Valid @RequestBody CompanyDriveCreateRequest req) {
        CompanyDrive d = new CompanyDrive();
        d.setCompanyName(req.companyName().trim());
        d.setRole(req.role().trim());
        d.setTier(req.tier() != null && !req.tier().isBlank() ? req.tier() : "Dream");
        d.setPackageLpa(req.packageLpa());
        d.setMinCgpa(req.minCgpa() != null ? req.minCgpa() : 7.0);
        d.setMinTenthPercentage(req.minTenthPercentage() != null ? req.minTenthPercentage() : 60.0);
        d.setMinTwelfthPercentage(req.minTwelfthPercentage() != null ? req.minTwelfthPercentage() : 60.0);
        d.setMaxActiveBacklogs(req.maxActiveBacklogs() != null ? req.maxActiveBacklogs() : 0);
        d.setMaxHistoryBacklogs(req.maxHistoryBacklogs() != null ? req.maxHistoryBacklogs() : 1);
        d.setEligibleBranches(req.eligibleBranches() != null ? req.eligibleBranches() : "CSE,IT,ECE");
        d.setRequiredSkills(req.requiredSkills() != null ? req.requiredSkills() : "Python,SQL");
        d.setDriveDate(req.driveDate() != null ? req.driveDate() : "");
        d.setRegistrationDeadline(req.registrationDeadline() != null ? req.registrationDeadline() : "");
        d.setStatus(req.status() != null && !req.status().isBlank() ? req.status() : "Upcoming");
        return toResponse(companyRepository.save(d));
    }

    @PutMapping("/{companyId}")
    @CacheEvict(value = "analyticsSummary", allEntries = true)
    public CompanyDriveResponse updateCompanyDrive(@PathVariable Long companyId, @Valid @RequestBody CompanyDriveUpdateRequest req) {
        CompanyDrive d = companyRepository.findById(companyId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Company drive not found"));

        if (req.companyName() != null) d.setCompanyName(req.companyName().trim());
        if (req.role() != null) d.setRole(req.role().trim());
        if (req.tier() != null) d.setTier(req.tier());
        if (req.packageLpa() != null) d.setPackageLpa(req.packageLpa());
        if (req.minCgpa() != null) d.setMinCgpa(req.minCgpa());
        if (req.minTenthPercentage() != null) d.setMinTenthPercentage(req.minTenthPercentage());
        if (req.minTwelfthPercentage() != null) d.setMinTwelfthPercentage(req.minTwelfthPercentage());
        if (req.maxActiveBacklogs() != null) d.setMaxActiveBacklogs(req.maxActiveBacklogs());
        if (req.maxHistoryBacklogs() != null) d.setMaxHistoryBacklogs(req.maxHistoryBacklogs());
        if (req.eligibleBranches() != null) d.setEligibleBranches(req.eligibleBranches());
        if (req.requiredSkills() != null) d.setRequiredSkills(req.requiredSkills());
        if (req.driveDate() != null) d.setDriveDate(req.driveDate());
        if (req.registrationDeadline() != null) d.setRegistrationDeadline(req.registrationDeadline());
        if (req.status() != null) d.setStatus(req.status());

        return toResponse(companyRepository.save(d));
    }

    @DeleteMapping("/{companyId}")
    @CacheEvict(value = "analyticsSummary", allEntries = true)
    public Map<String, String> deleteCompanyDrive(@PathVariable Long companyId) {
        CompanyDrive d = companyRepository.findById(companyId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Company drive not found"));
        String label = d.getCompanyName() + " - " + d.getRole();
        companyRepository.delete(d);
        return Map.of("message", "Company drive '" + label + "' deleted successfully");
    }

    private CompanyDriveResponse toResponse(CompanyDrive c) {
        return new CompanyDriveResponse(
            c.getId(), c.getCompanyName(), c.getRole(), c.getTier(), c.getPackageLpa(),
            c.getMinCgpa(), c.getMinTenthPercentage(), c.getMinTwelfthPercentage(),
            c.getMaxActiveBacklogs(), c.getMaxHistoryBacklogs(),
            c.getEligibleBranches(), c.getRequiredSkills(),
            c.getDriveDate(), c.getRegistrationDeadline(), c.getStatus()
        );
    }
}
