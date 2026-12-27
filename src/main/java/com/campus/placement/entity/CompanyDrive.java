package com.campus.placement.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "company_drives",
    indexes = {
        @Index(name = "idx_company_name", columnList = "company_name"),
        @Index(name = "idx_company_tier", columnList = "tier")
    }
)
public class CompanyDrive {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "company_name", nullable = false, length = 100)
    private String companyName;

    @Column(nullable = false, length = 100)
    private String role;

    @Column(length = 50)
    private String tier = "Dream";

    @Column(name = "package_lpa", nullable = false)
    private Double packageLpa;

    @Column(name = "min_cgpa", nullable = false)
    private Double minCgpa = 7.0;

    @Column(name = "min_tenth_percentage", nullable = false)
    private Double minTenthPercentage = 60.0;

    @Column(name = "min_twelfth_percentage", nullable = false)
    private Double minTwelfthPercentage = 60.0;

    @Column(name = "max_active_backlogs", nullable = false)
    private Integer maxActiveBacklogs = 0;

    @Column(name = "max_history_backlogs", nullable = false)
    private Integer maxHistoryBacklogs = 1;

    @Column(name = "eligible_branches", length = 255)
    private String eligibleBranches = "CSE,IT,ECE";

    @Column(name = "required_skills", length = 255)
    private String requiredSkills = "Python,SQL";

    @Column(name = "drive_date", length = 50)
    private String driveDate = "";

    @Column(name = "registration_deadline", length = 50)
    private String registrationDeadline = "";

    @Column(length = 50)
    private String status = "Upcoming";

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    public CompanyDrive() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getTier() { return tier; }
    public void setTier(String tier) { this.tier = tier; }

    public Double getPackageLpa() { return packageLpa; }
    public void setPackageLpa(Double packageLpa) { this.packageLpa = packageLpa; }

    public Double getMinCgpa() { return minCgpa; }
    public void setMinCgpa(Double minCgpa) { this.minCgpa = minCgpa; }

    public Double getMinTenthPercentage() { return minTenthPercentage; }
    public void setMinTenthPercentage(Double minTenthPercentage) { this.minTenthPercentage = minTenthPercentage; }

    public Double getMinTwelfthPercentage() { return minTwelfthPercentage; }
    public void setMinTwelfthPercentage(Double minTwelfthPercentage) { this.minTwelfthPercentage = minTwelfthPercentage; }

    public Integer getMaxActiveBacklogs() { return maxActiveBacklogs; }
    public void setMaxActiveBacklogs(Integer maxActiveBacklogs) { this.maxActiveBacklogs = maxActiveBacklogs; }

    public Integer getMaxHistoryBacklogs() { return maxHistoryBacklogs; }
    public void setMaxHistoryBacklogs(Integer maxHistoryBacklogs) { this.maxHistoryBacklogs = maxHistoryBacklogs; }

    public String getEligibleBranches() { return eligibleBranches; }
    public void setEligibleBranches(String eligibleBranches) { this.eligibleBranches = eligibleBranches; }

    public String getRequiredSkills() { return requiredSkills; }
    public void setRequiredSkills(String requiredSkills) { this.requiredSkills = requiredSkills; }

    public String getDriveDate() { return driveDate; }
    public void setDriveDate(String driveDate) { this.driveDate = driveDate; }

    public String getRegistrationDeadline() { return registrationDeadline; }
    public void setRegistrationDeadline(String registrationDeadline) { this.registrationDeadline = registrationDeadline; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
