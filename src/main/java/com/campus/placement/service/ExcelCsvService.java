package com.campus.placement.service;

import com.campus.placement.dto.EligibilityDtos.EligibilityFilterRequest;
import com.campus.placement.dto.StudentDtos.BulkUploadResponse;
import com.campus.placement.entity.Student;
import com.campus.placement.exception.ApiException;
import com.campus.placement.repository.StudentRepository;
import com.campus.placement.service.EligibilityAnalyticsService.EligibilityEvaluation;
import com.campus.placement.service.EligibilityAnalyticsService.ResolvedCriteria;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class ExcelCsvService {

    private static final Map<String, String> COLUMN_ALIASES = Map.ofEntries(
        Map.entry("roll_no", "roll_number"),
        Map.entry("rollno", "roll_number"),
        Map.entry("roll number", "roll_number"),
        Map.entry("student_name", "name"),
        Map.entry("student name", "name"),
        Map.entry("branch", "department"),
        Map.entry("dept", "department"),
        Map.entry("10th", "tenth_percentage"),
        Map.entry("10th_percentage", "tenth_percentage"),
        Map.entry("12th", "twelfth_percentage"),
        Map.entry("12th_percentage", "twelfth_percentage"),
        Map.entry("backlogs", "active_backlogs"),
        Map.entry("active backlogs", "active_backlogs"),
        Map.entry("status", "placement_status")
    );

    private final StudentRepository studentRepository;
    private final EligibilityAnalyticsService analyticsService;

    public ExcelCsvService(StudentRepository studentRepository, EligibilityAnalyticsService analyticsService) {
        this.studentRepository = studentRepository;
        this.analyticsService = analyticsService;
    }

    @CacheEvict(value = "analyticsSummary", allEntries = true)
    public BulkUploadResponse importStudents(MultipartFile file) {
        String filename = file.getOriginalFilename() != null ? file.getOriginalFilename().toLowerCase(Locale.ROOT) : "";
        if (!filename.endsWith(".csv") && !filename.endsWith(".xlsx")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please upload a valid CSV or Excel (.xlsx) file");
        }

        List<Map<String, String>> rows;
        try {
            if (filename.endsWith(".csv")) {
                rows = parseCsvRows(file.getInputStream());
            } else {
                rows = parseExcelRows(file.getInputStream());
            }
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Failed to parse file: " + e.getMessage());
        }

        if (rows.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Uploaded file contains no student records.");
        }

        Set<String> cols = rows.get(0).keySet();
        List<String> required = List.of("roll_number", "name", "department", "cgpa", "tenth_percentage", "twelfth_percentage");
        List<String> missing = required.stream().filter(r -> !cols.contains(r)).toList();
        if (!missing.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Missing required columns in file: " + String.join(", ", missing));
        }

        int imported = 0;
        int updated = 0;

        for (Map<String, String> row : rows) {
            String roll = row.getOrDefault("roll_number", "").trim().toUpperCase(Locale.ROOT);
            if (roll.isEmpty()) continue;

            String email = row.getOrDefault("email", roll.toLowerCase(Locale.ROOT) + "@campus.edu").trim();
            Optional<Student> existingOpt = studentRepository.findByRollNumberIgnoreCase(roll);
            Student student = existingOpt.orElseGet(Student::new);
            boolean isNew = existingOpt.isEmpty();

            student.setRollNumber(roll);
            student.setName(row.getOrDefault("name", "").trim());
            student.setEmail(email);
            student.setGender(capitalizeFirst(row.getOrDefault("gender", "Other")));
            student.setDepartment(row.getOrDefault("department", "CSE").trim().toUpperCase(Locale.ROOT));
            student.setCgpa(parseDouble(row.get("cgpa"), 7.0));
            student.setTenthPercentage(parseDouble(row.get("tenth_percentage"), 60.0));
            student.setTwelfthPercentage(parseDouble(row.get("twelfth_percentage"), 60.0));
            int activeB = parseInt(row.get("active_backlogs"), 0);
            student.setActiveBacklogs(activeB);
            student.setHistoryOfBacklogs(parseInt(row.get("history_of_backlogs"), activeB));
            student.setSkills(row.getOrDefault("skills", "").trim());
            student.setProjectsCount(parseInt(row.get("projects_count"), 0));
            student.setInternshipsCount(parseInt(row.get("internships_count"), 0));
            student.setCertificationsCount(parseInt(row.get("certifications_count"), 0));
            student.setPlacementStatus(row.getOrDefault("placement_status", "Unplaced").trim());

            String placedCompany = row.get("placed_company");
            student.setPlacedCompany(placedCompany != null && !placedCompany.isBlank() ? placedCompany.trim() : null);
            String pkg = row.get("package_lpa");
            student.setPackageLpa(pkg != null && !pkg.isBlank() ? parseDouble(pkg, 0.0) : null);

            studentRepository.save(student);
            if (isNew) imported++;
            else updated++;
        }

        return new BulkUploadResponse(
            "Successfully processed " + rows.size() + " records.",
            imported,
            updated
        );
    }

    public byte[] generateSampleCsv() {
        try (StringWriter sw = new StringWriter();
             CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT.builder()
                 .setHeader("roll_number", "name", "email", "gender", "department", "cgpa",
                     "tenth_percentage", "twelfth_percentage", "active_backlogs",
                     "history_of_backlogs", "skills", "projects_count",
                     "internships_count", "certifications_count", "placement_status")
                 .build())) {
            printer.printRecord("21CS099", "Devansh Patel", "devansh.patel@campus.edu", "Male", "CSE", 8.45,
                85.5, 87.0, 0, 0, "Python, SQL, React, Docker", 2, 1, 1, "Unplaced");
            printer.printRecord("21EC088", "Riya Sharma", "riya.sharma@campus.edu", "Female", "ECE", 7.9,
                82.0, 80.5, 0, 0, "C, Embedded Systems, Python, Verilog", 2, 1, 1, "Unplaced");
            printer.flush();
            return sw.toString().getBytes(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to generate sample CSV");
        }
    }

    public byte[] exportStudentsCsv() {
        List<Student> students = studentRepository.findAllByOrderByCgpaDesc();
        try (StringWriter sw = new StringWriter();
             CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT.builder()
                 .setHeader("Roll Number", "Name", "Email", "Department", "Gender", "CGPA",
                     "10th %", "12th %", "Active Backlogs", "Skills", "Readiness Score",
                     "Placement Status", "Placed Company", "Package (LPA)")
                 .build())) {
            for (Student s : students) {
                printer.printRecord(
                    s.getRollNumber(), s.getName(), s.getEmail(), s.getDepartment(), s.getGender(),
                    s.getCgpa(), s.getTenthPercentage(), s.getTwelfthPercentage(), s.getActiveBacklogs(),
                    s.getSkills(), analyticsService.calculateReadinessScore(s),
                    s.getPlacementStatus(), s.getPlacedCompany() != null ? s.getPlacedCompany() : "",
                    s.getPackageLpa() != null ? s.getPackageLpa() : ""
                );
            }
            printer.flush();
            return sw.toString().getBytes(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to export students CSV");
        }
    }

    public byte[] exportEligibleCsv(EligibilityFilterRequest req, boolean onlyEligible) {
        ResolvedCriteria criteria = analyticsService.resolveCriteria(req);
        List<Student> students = studentRepository.findAllByOrderByCgpaDesc();

        try (StringWriter sw = new StringWriter();
             CSVPrinter printer = new CSVPrinter(sw, CSVFormat.DEFAULT.builder()
                 .setHeader("Roll Number", "Name", "Department", "Gender", "CGPA",
                     "10th %", "12th %", "Active Backlogs", "Skills",
                     "Eligibility Status", "Disqualification Reasons", "Readiness Score", "Skill Match %")
                 .build())) {
            for (Student s : students) {
                double readiness = analyticsService.calculateReadinessScore(s);
                EligibilityEvaluation eval = analyticsService.evaluateStudent(
                    s, criteria.minCgpa(), criteria.minTenthPercentage(), criteria.minTwelfthPercentage(),
                    criteria.maxActiveBacklogs(), criteria.maxHistoryBacklogs(),
                    criteria.eligibleBranches(), criteria.requiredSkills(), criteria.genderFilter()
                );
                if (onlyEligible && !eval.isEligible()) continue;

                printer.printRecord(
                    s.getRollNumber(), s.getName(), s.getDepartment(), s.getGender(), s.getCgpa(),
                    s.getTenthPercentage(), s.getTwelfthPercentage(), s.getActiveBacklogs(), s.getSkills(),
                    eval.isEligible() ? "ELIGIBLE" : "INELIGIBLE",
                    eval.reasons().isEmpty() ? "None" : String.join("; ", eval.reasons()),
                    readiness,
                    eval.skillMatchPercentage() + "%"
                );
            }
            printer.flush();
            return sw.toString().getBytes(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to export eligible CSV");
        }
    }

    public byte[] exportEligibleExcel(EligibilityFilterRequest req, boolean onlyEligible) {
        ResolvedCriteria criteria = analyticsService.resolveCriteria(req);
        List<Student> students = studentRepository.findAllByOrderByCgpaDesc();

        try (XSSFWorkbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet("Eligible Candidates");

            String[] headers = {
                "Roll Number", "Name", "Department", "Gender", "CGPA",
                "10th %", "12th %", "Active Backlogs", "Skills",
                "Eligibility Status", "Disqualification Reasons", "Readiness Score", "Skill Match %"
            };

            CellStyle headerStyle = wb.createCellStyle();
            headerStyle.setFillForegroundColor(new XSSFColor(new byte[]{(byte) 30, (byte) 58, (byte) 138}, null));
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            Font headerFont = wb.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            headerStyle.setFont(headerFont);

            CellStyle eligibleStyle = wb.createCellStyle();
            eligibleStyle.setFillForegroundColor(new XSSFColor(new byte[]{(byte) 220, (byte) 252, (byte) 231}, null));
            eligibleStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            eligibleStyle.setAlignment(HorizontalAlignment.CENTER);
            Font eligFont = wb.createFont();
            eligFont.setBold(true);
            eligFont.setColor(IndexedColors.DARK_GREEN.getIndex());
            eligibleStyle.setFont(eligFont);

            CellStyle ineligibleStyle = wb.createCellStyle();
            ineligibleStyle.setFillForegroundColor(new XSSFColor(new byte[]{(byte) 254, (byte) 226, (byte) 226}, null));
            ineligibleStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            ineligibleStyle.setAlignment(HorizontalAlignment.CENTER);
            Font ineligFont = wb.createFont();
            ineligFont.setBold(true);
            ineligFont.setColor(IndexedColors.DARK_RED.getIndex());
            ineligibleStyle.setFont(ineligFont);

            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell c = headerRow.createCell(i);
                c.setCellValue(headers[i]);
                c.setCellStyle(headerStyle);
            }

            int rowIdx = 1;
            for (Student s : students) {
                double readiness = analyticsService.calculateReadinessScore(s);
                EligibilityEvaluation eval = analyticsService.evaluateStudent(
                    s, criteria.minCgpa(), criteria.minTenthPercentage(), criteria.minTwelfthPercentage(),
                    criteria.maxActiveBacklogs(), criteria.maxHistoryBacklogs(),
                    criteria.eligibleBranches(), criteria.requiredSkills(), criteria.genderFilter()
                );
                if (onlyEligible && !eval.isEligible()) continue;

                Row row = sheet.createRow(rowIdx++);
                row.createCell(0).setCellValue(s.getRollNumber());
                row.createCell(1).setCellValue(s.getName());
                row.createCell(2).setCellValue(s.getDepartment());
                row.createCell(3).setCellValue(s.getGender());
                row.createCell(4).setCellValue(s.getCgpa());
                row.createCell(5).setCellValue(s.getTenthPercentage());
                row.createCell(6).setCellValue(s.getTwelfthPercentage());
                row.createCell(7).setCellValue(s.getActiveBacklogs());
                row.createCell(8).setCellValue(s.getSkills() != null ? s.getSkills() : "");
                Cell statusCell = row.createCell(9);
                statusCell.setCellValue(eval.isEligible() ? "ELIGIBLE" : "INELIGIBLE");
                statusCell.setCellStyle(eval.isEligible() ? eligibleStyle : ineligibleStyle);
                row.createCell(10).setCellValue(eval.reasons().isEmpty() ? "None" : String.join("; ", eval.reasons()));
                row.createCell(11).setCellValue(readiness);
                row.createCell(12).setCellValue(eval.skillMatchPercentage() + "%");
            }

            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
                int w = sheet.getColumnWidth(i);
                sheet.setColumnWidth(i, Math.min(w + 512, 12000));
            }

            wb.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to generate Excel workbook");
        }
    }

    private List<Map<String, String>> parseCsvRows(InputStream is) throws IOException {
        List<Map<String, String>> result = new ArrayList<>();
        try (Reader reader = new InputStreamReader(is, StandardCharsets.UTF_8);
             CSVParser parser = CSVFormat.DEFAULT.builder()
                 .setHeader()
                 .setSkipHeaderRecord(true)
                 .setIgnoreHeaderCase(true)
                 .setTrim(true)
                 .build()
                 .parse(reader)) {
            Map<String, String> normalizedHeaders = new LinkedHashMap<>();
            for (String h : parser.getHeaderNames()) {
                normalizedHeaders.put(h, normalizeColumn(h));
            }
            for (CSVRecord rec : parser) {
                Map<String, String> row = new LinkedHashMap<>();
                for (Map.Entry<String, String> entry : normalizedHeaders.entrySet()) {
                    row.put(entry.getValue(), rec.isMapped(entry.getKey()) ? rec.get(entry.getKey()) : "");
                }
                result.add(row);
            }
        }
        return result;
    }

    private List<Map<String, String>> parseExcelRows(InputStream is) throws IOException {
        List<Map<String, String>> result = new ArrayList<>();
        DataFormatter formatter = new DataFormatter();
        try (Workbook wb = WorkbookFactory.create(is)) {
            Sheet sheet = wb.getSheetAt(0);
            Iterator<Row> rowIter = sheet.iterator();
            if (!rowIter.hasNext()) return result;

            Row headerRow = rowIter.next();
            List<String> headers = new ArrayList<>();
            for (int i = 0; i < headerRow.getLastCellNum(); i++) {
                headers.add(normalizeColumn(formatter.formatCellValue(headerRow.getCell(i))));
            }

            while (rowIter.hasNext()) {
                Row r = rowIter.next();
                Map<String, String> map = new LinkedHashMap<>();
                boolean hasAny = false;
                for (int i = 0; i < headers.size(); i++) {
                    String val = formatter.formatCellValue(r.getCell(i)).trim();
                    if (!val.isEmpty()) hasAny = true;
                    map.put(headers.get(i), val);
                }
                if (hasAny) result.add(map);
            }
        }
        return result;
    }

    private String normalizeColumn(String raw) {
        String key = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
        return COLUMN_ALIASES.getOrDefault(key, key);
    }

    private double parseDouble(String v, double def) {
        if (v == null || v.isBlank()) return def;
        try { return Double.parseDouble(v.trim()); } catch (NumberFormatException e) { return def; }
    }

    private int parseInt(String v, int def) {
        if (v == null || v.isBlank()) return def;
        try { return (int) Double.parseDouble(v.trim()); } catch (NumberFormatException e) { return def; }
    }

    private String capitalizeFirst(String s) {
        if (s == null || s.isBlank()) return "Other";
        String t = s.trim();
        return Character.toUpperCase(t.charAt(0)) + t.substring(1).toLowerCase(Locale.ROOT);
    }
}
