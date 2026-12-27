package com.campus.placement.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "students",
    indexes = {
        @Index(name = "idx_student_roll", columnList = "roll_number", unique = true),
        @Index(name = "idx_student_email", columnList = "email", unique = true),
        @Index(name = "idx_student_dept", columnList = "department"),
        @Index(name = "idx_student_cgpa", columnList = "cgpa")
    }
)
public class Student {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "roll_number", nullable = false, unique = true, length = 50)
    private String rollNumber;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, unique = true, length = 100)
    private String email;

    @Column(length = 20)
    private String gender = "Other";

    @Column(nullable = false, length = 50)
    private String department;

    @Column(nullable = false)
    private Double cgpa;

    @Column(name = "tenth_percentage", nullable = false)
    private Double tenthPercentage;

    @Column(name = "twelfth_percentage", nullable = false)
    private Double twelfthPercentage;

    @Column(name = "active_backlogs", nullable = false)
    private Integer activeBacklogs = 0;

    @Column(name = "history_of_backlogs", nullable = false)
    private Integer historyOfBacklogs = 0;

    @Column(columnDefinition = "TEXT")
    private String skills = "";

    @Column(name = "projects_count")
    private Integer projectsCount = 0;

    @Column(name = "internships_count")
    private Integer internshipsCount = 0;

    @Column(name = "certifications_count")
    private Integer certificationsCount = 0;

    @Column(name = "placement_status", length = 50)
    private String placementStatus = "Unplaced";

    @Column(name = "placed_company", length = 100)
    private String placedCompany;

    @Column(name = "package_lpa")
    private Double packageLpa;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    public Student() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getRollNumber() { return rollNumber; }
    public void setRollNumber(String rollNumber) { this.rollNumber = rollNumber; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public Double getCgpa() { return cgpa; }
    public void setCgpa(Double cgpa) { this.cgpa = cgpa; }

    public Double getTenthPercentage() { return tenthPercentage; }
    public void setTenthPercentage(Double tenthPercentage) { this.tenthPercentage = tenthPercentage; }

    public Double getTwelfthPercentage() { return twelfthPercentage; }
    public void setTwelfthPercentage(Double twelfthPercentage) { this.twelfthPercentage = twelfthPercentage; }

    public Integer getActiveBacklogs() { return activeBacklogs; }
    public void setActiveBacklogs(Integer activeBacklogs) { this.activeBacklogs = activeBacklogs; }

    public Integer getHistoryOfBacklogs() { return historyOfBacklogs; }
    public void setHistoryOfBacklogs(Integer historyOfBacklogs) { this.historyOfBacklogs = historyOfBacklogs; }

    public String getSkills() { return skills; }
    public void setSkills(String skills) { this.skills = skills; }

    public Integer getProjectsCount() { return projectsCount; }
    public void setProjectsCount(Integer projectsCount) { this.projectsCount = projectsCount; }

    public Integer getInternshipsCount() { return internshipsCount; }
    public void setInternshipsCount(Integer internshipsCount) { this.internshipsCount = internshipsCount; }

    public Integer getCertificationsCount() { return certificationsCount; }
    public void setCertificationsCount(Integer certificationsCount) { this.certificationsCount = certificationsCount; }

    public String getPlacementStatus() { return placementStatus; }
    public void setPlacementStatus(String placementStatus) { this.placementStatus = placementStatus; }

    public String getPlacedCompany() { return placedCompany; }
    public void setPlacedCompany(String placedCompany) { this.placedCompany = placedCompany; }

    public Double getPackageLpa() { return packageLpa; }
    public void setPackageLpa(Double packageLpa) { this.packageLpa = packageLpa; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
