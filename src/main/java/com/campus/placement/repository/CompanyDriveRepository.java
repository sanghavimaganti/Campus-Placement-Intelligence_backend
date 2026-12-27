package com.campus.placement.repository;

import com.campus.placement.entity.CompanyDrive;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CompanyDriveRepository extends JpaRepository<CompanyDrive, Long> {

    List<CompanyDrive> findAllByOrderByPackageLpaDesc();

    Optional<CompanyDrive> findFirstByCompanyNameIgnoreCase(String companyName);
}
