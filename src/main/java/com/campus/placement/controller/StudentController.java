package com.campus.placement.controller;

import com.campus.placement.dto.StudentDtos.*;
import com.campus.placement.entity.CompanyDrive;
import com.campus.placement.entity.Student;
import com.campus.placement.entity.User;
import com.campus.placement.exception.ApiException;
import com.campus.placement.repository.CompanyDriveRepository;
import com.campus.placement.repository.StudentRepository;
import com.campus.placement.repository.UserRepository;
import com.campus.placement.service.EligibilityAnalyticsService;
import com.campus.placement.service.EligibilityAnalyticsService.EligibilityEvaluation;
import com.campus.placement.service.ExcelCsvService;
import jakarta.validation.Valid;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/students")
public class StudentController {

    private final StudentRepository studentRepository;
    private final CompanyDriveRepository companyRepository;
    private final UserRepository userRepository;
    private final EligibilityAnalyticsService analyticsService;
    private final ExcelCsvService excelCsvService;

    public StudentController(
        StudentRepository studentRepository,
        CompanyDriveRepository companyRepository,
        UserRepository userRepository,
        EligibilityAnalyticsService analyticsService,
        ExcelCsvService excelCsvService
    ) {
        this.studentRepository = studentRepository;
        this.companyRepository = companyRepository;
        this.userRepository = userRepository;
        this.analyticsService = analyticsService;
        this.excelCsvService = excelCsvService;
    }

    @GetMapping
    public List<StudentResponse> getStudents(
        @RequestParam(required = false) String search,
        @RequestParam(required = false) String department,
        @RequestParam(required = false) String status,
        @RequestParam(name = "min_cgpa", required = false) Double minCgpa,
        @RequestParam(defaultValue = "0") int skip,
        @RequestParam(defaultValue = "100") int limit
    ) {
        String searchLower = search != null && !search.isBlank() ? search.trim().toLowerCase(Locale.ROOT) : null;
        int cappedLimit = Math.min(Math.max(limit, 1), 500);
        int safeSkip = Math.max(skip, 0);

        return studentRepository.findAllByOrderByCgpaDesc().stream()
            .filter(s -> searchLower == null
                || s.getName().toLowerCase(Locale.ROOT).contains(searchLower)
                || s.getRollNumber().toLowerCase(Locale.ROOT).contains(searchLower))
            .filter(s -> department == null || department.isBlank() || "All".equalsIgnoreCase(department)
                || department.equalsIgnoreCase(s.getDepartment()))
            .filter(s -> status == null || status.isBlank() || "All".equalsIgnoreCase(status)
                || status.equalsIgnoreCase(s.getPlacementStatus()))
            .filter(s -> minCgpa == null || (s.getCgpa() != null && s.getCgpa() >= minCgpa))
            .skip(safeSkip)
            .limit(cappedLimit)
            .map(s -> analyticsService.toStudentResponse(s, analyticsService.calculateReadinessScore(s)))
            .toList();
    }

    @GetMapping("/{studentId}")
    public StudentDetailResponse getStudentDetail(@PathVariable Long studentId) {
        Student student = studentRepository.findById(studentId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));

        double readiness = analyticsService.calculateReadinessScore(student);
        List<CompanyDrive> drives = companyRepository.findAllByOrderByPackageLpaDesc();
        List<EligibleDriveSummary> driveSummaries = new ArrayList<>(drives.size());

        for (CompanyDrive drive : drives) {
            EligibilityEvaluation eval = analyticsService.evaluateStudentAgainstDrive(student, drive);
            driveSummaries.add(new EligibleDriveSummary(
                drive.getId(),
                drive.getCompanyName(),
                drive.getRole(),
                drive.getTier(),
                drive.getPackageLpa(),
                eval.isEligible(),
                eval.reasons(),
                eval.skillMatchPercentage(),
                eval.matchedSkills(),
                eval.missingSkills()
            ));
        }

        return new StudentDetailResponse(
            student.getId(),
            student.getRollNumber(),
            student.getName(),
            student.getEmail(),
            student.getGender(),
            student.getDepartment(),
            student.getCgpa(),
            student.getTenthPercentage(),
            student.getTwelfthPercentage(),
            student.getActiveBacklogs(),
            student.getHistoryOfBacklogs(),
            student.getSkills(),
            student.getProjectsCount(),
            student.getInternshipsCount(),
            student.getCertificationsCount(),
            student.getPlacementStatus(),
            student.getPlacedCompany(),
            student.getPackageLpa(),
            readiness,
            driveSummaries
        );
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @CacheEvict(value = "analyticsSummary", allEntries = true)
    public StudentResponse createStudent(@Valid @RequestBody StudentCreateRequest req) {
        String roll = req.rollNumber().trim().toUpperCase(Locale.ROOT);
        String email = req.email().trim().toLowerCase(Locale.ROOT);

        if (studentRepository.findByRollNumberIgnoreCase(roll).isPresent()
            || studentRepository.findByEmailIgnoreCase(email).isPresent()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Student with this roll number or email already exists");
        }

        Student s = new Student();
        s.setRollNumber(roll);
        s.setName(req.name().trim());
        s.setEmail(email);
        s.setGender(req.gender() != null ? req.gender() : "Other");
        s.setDepartment(req.department().trim().toUpperCase(Locale.ROOT));
        s.setCgpa(req.cgpa());
        s.setTenthPercentage(req.tenthPercentage());
        s.setTwelfthPercentage(req.twelfthPercentage());
        s.setActiveBacklogs(req.activeBacklogs() != null ? req.activeBacklogs() : 0);
        s.setHistoryOfBacklogs(req.historyOfBacklogs() != null ? req.historyOfBacklogs() : 0);
        s.setSkills(req.skills() != null ? req.skills().trim() : "");
        s.setProjectsCount(req.projectsCount() != null ? req.projectsCount() : 0);
        s.setInternshipsCount(req.internshipsCount() != null ? req.internshipsCount() : 0);
        s.setCertificationsCount(req.certificationsCount() != null ? req.certificationsCount() : 0);
        s.setPlacementStatus(req.placementStatus() != null ? req.placementStatus() : "Unplaced");
        s.setPlacedCompany(req.placedCompany());
        s.setPackageLpa(req.packageLpa());

        s = studentRepository.save(s);
        return analyticsService.toStudentResponse(s, analyticsService.calculateReadinessScore(s));
    }

    @PutMapping("/{studentId}")
    @CacheEvict(value = "analyticsSummary", allEntries = true)
    public StudentResponse updateStudent(@PathVariable Long studentId, @Valid @RequestBody StudentUpdateRequest req) {
        Student student = studentRepository.findById(studentId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));

        if (req.name() != null) student.setName(req.name().trim());
        if (req.email() != null) student.setEmail(req.email().trim().toLowerCase(Locale.ROOT));
        if (req.gender() != null) student.setGender(req.gender());
        if (req.department() != null) student.setDepartment(req.department().trim().toUpperCase(Locale.ROOT));
        if (req.cgpa() != null) student.setCgpa(req.cgpa());
        if (req.tenthPercentage() != null) student.setTenthPercentage(req.tenthPercentage());
        if (req.twelfthPercentage() != null) student.setTwelfthPercentage(req.twelfthPercentage());
        if (req.activeBacklogs() != null) student.setActiveBacklogs(req.activeBacklogs());
        if (req.historyOfBacklogs() != null) student.setHistoryOfBacklogs(req.historyOfBacklogs());
        if (req.skills() != null) student.setSkills(req.skills().trim());
        if (req.projectsCount() != null) student.setProjectsCount(req.projectsCount());
        if (req.internshipsCount() != null) student.setInternshipsCount(req.internshipsCount());
        if (req.certificationsCount() != null) student.setCertificationsCount(req.certificationsCount());
        if (req.placementStatus() != null) {
            student.setPlacementStatus(req.placementStatus());
            if ("Unplaced".equalsIgnoreCase(req.placementStatus())) {
                student.setPlacedCompany(null);
                student.setPackageLpa(null);
            }
        }
        if (req.placedCompany() != null) student.setPlacedCompany(req.placedCompany().isBlank() ? null : req.placedCompany().trim());
        if (req.packageLpa() != null) student.setPackageLpa(req.packageLpa());

        if (req.name() != null || req.email() != null) {
            userRepository.findByStudentIdOrEmailIgnoreCase(student.getId(), student.getEmail()).ifPresent(u -> {
                if (req.name() != null && !req.name().isBlank()) u.setName(req.name().trim());
                if (req.email() != null && !req.email().isBlank()) u.setEmail(req.email().trim().toLowerCase(Locale.ROOT));
                userRepository.save(u);
            });
        }

        student = studentRepository.save(student);
        return analyticsService.toStudentResponse(student, analyticsService.calculateReadinessScore(student));
    }

    @DeleteMapping("/{studentId}")
    @CacheEvict(value = "analyticsSummary", allEntries = true)
    public Map<String, String> deleteStudent(@PathVariable Long studentId) {
        Student student = studentRepository.findById(studentId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Student not found"));
        String roll = student.getRollNumber();
        userRepository.findByStudentId(studentId).ifPresent(userRepository::delete);
        studentRepository.delete(student);
        return Map.of("message", "Student '" + roll + "' successfully deleted");
    }

    @PostMapping(value = "/upload-csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public BulkUploadResponse uploadStudentsCsv(@RequestParam("file") MultipartFile file) {
        return excelCsvService.importStudents(file);
    }

    @GetMapping("/sample-csv/download")
    public ResponseEntity<byte[]> downloadSampleCsv() {
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=sample_placement_students.csv")
            .contentType(MediaType.parseMediaType("text/csv"))
            .body(excelCsvService.generateSampleCsv());
    }

    @GetMapping("/export-csv")
    public ResponseEntity<byte[]> exportAllStudentsCsv() {
        return ResponseEntity.ok()
            .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=campus_students_directory.csv")
            .contentType(MediaType.parseMediaType("text/csv"))
            .body(excelCsvService.exportStudentsCsv());
    }
}
