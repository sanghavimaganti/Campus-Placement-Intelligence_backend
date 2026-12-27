package com.campus.placement.controller;

import com.campus.placement.dto.EligibilityDtos.*;
import com.campus.placement.service.EligibilityAnalyticsService;
import com.campus.placement.service.EligibilityAnalyticsService.ResolvedCriteria;
import com.campus.placement.service.ExcelCsvService;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/eligibility")
public class EligibilityController {

    private final EligibilityAnalyticsService analyticsService;
    private final ExcelCsvService excelCsvService;

    public EligibilityController(EligibilityAnalyticsService analyticsService, ExcelCsvService excelCsvService) {
        this.analyticsService = analyticsService;
        this.excelCsvService = excelCsvService;
    }

    @PostMapping("/evaluate")
    public EligibilityResultResponse evaluateEligibility(@RequestBody EligibilityFilterRequest request) {
        return analyticsService.evaluatePool(request);
    }

    @PostMapping("/skill-gap")
    public SkillGapResponse checkSkillGap(@Valid @RequestBody SkillGapRequest request) {
        return analyticsService.checkSkillGap(request);
    }

    @PostMapping("/what-if-simulator")
    public WhatIfResponse simulateWhatIf(@Valid @RequestBody WhatIfRequest request) {
        return analyticsService.simulateWhatIf(request);
    }

    @PostMapping("/export-csv")
    public ResponseEntity<byte[]> exportEligibleCsv(
        @RequestBody EligibilityFilterRequest request,
        @RequestParam(name = "only_eligible", defaultValue = "true") boolean onlyEligible
    ) {
        ResolvedCriteria criteria = analyticsService.resolveCriteria(request);
        String filename = "eligible_students_" + criteria.companyName().replace(' ', '_') + ".csv";
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename)
            .contentType(MediaType.parseMediaType("text/csv"))
            .body(excelCsvService.exportEligibleCsv(request, onlyEligible));
    }

    @PostMapping("/export-excel")
    public ResponseEntity<byte[]> exportEligibleExcel(
        @RequestBody EligibilityFilterRequest request,
        @RequestParam(name = "only_eligible", defaultValue = "true") boolean onlyEligible
    ) {
        ResolvedCriteria criteria = analyticsService.resolveCriteria(request);
        String filename = "eligible_candidates_" + criteria.companyName().replace(' ', '_') + ".xlsx";
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename)
            .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
            .body(excelCsvService.exportEligibleExcel(request, onlyEligible));
    }
}
