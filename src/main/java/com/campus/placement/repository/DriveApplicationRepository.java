package com.campus.placement.repository;

import com.campus.placement.entity.DriveApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface DriveApplicationRepository extends JpaRepository<DriveApplication, Long> {

    Optional<DriveApplication> findByStudentIdAndCompanyDriveId(Long studentId, Long companyDriveId);

    List<DriveApplication> findByStudentIdOrderByAppliedAtDesc(Long studentId);

    List<DriveApplication> findByCompanyDriveIdOrderByAppliedAtDesc(Long companyDriveId);
}
