package com.campus.placement.config;

import com.campus.placement.entity.CompanyDrive;
import com.campus.placement.entity.DriveApplication;
import com.campus.placement.entity.Student;
import com.campus.placement.entity.User;
import com.campus.placement.repository.CompanyDriveRepository;
import com.campus.placement.repository.DriveApplicationRepository;
import com.campus.placement.repository.StudentRepository;
import com.campus.placement.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;

@Component
public class DatabaseSeeder implements CommandLineRunner {

    private final CompanyDriveRepository companyRepository;
    private final StudentRepository studentRepository;
    private final UserRepository userRepository;
    private final DriveApplicationRepository applicationRepository;
    private final PasswordEncoder passwordEncoder;

    public DatabaseSeeder(
        CompanyDriveRepository companyRepository,
        StudentRepository studentRepository,
        UserRepository userRepository,
        DriveApplicationRepository applicationRepository,
        PasswordEncoder passwordEncoder
    ) {
        this.companyRepository = companyRepository;
        this.studentRepository = studentRepository;
        this.userRepository = userRepository;
        this.applicationRepository = applicationRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        seedCompanies();
        seedStudents();
        seedAdmin();
        seedApplications();
    }

    private void seedCompanies() {
        if (companyRepository.count() > 0) return;
        List<CompanyDrive> drives = List.of(
            buildDrive("Google", "Associate Software Engineer", "Super Dream", 28.5, 8.5, 75.0, 75.0, 0, 0, "CSE,IT,AIDS", "Python,Data Structures,Algorithms,Distributed Systems", "2026-11-15", "2026-11-05"),
            buildDrive("Microsoft", "Software Engineer (SDE 1)", "Super Dream", 24.0, 8.0, 70.0, 70.0, 0, 1, "CSE,IT,ECE,AIDS", "C++,Data Structures,Operating Systems,Cloud Computing", "2026-11-20", "2026-11-10"),
            buildDrive("Amazon", "Cloud Support Associate / SDE", "Super Dream", 20.0, 7.8, 70.0, 70.0, 0, 1, "CSE,IT,ECE,EEE", "Python,Linux,AWS,Networking", "2026-11-25", "2026-11-18"),
            buildDrive("Qualcomm", "Hardware & Firmware Engineer", "Super Dream", 16.5, 7.5, 65.0, 65.0, 0, 0, "ECE,EEE,CSE", "C,Embedded Systems,Verilog,Microcontrollers", "2026-12-02", "2026-11-26"),
            buildDrive("Deloitte", "Analyst - Technology Consulting", "Dream", 10.5, 7.0, 65.0, 65.0, 0, 1, "CSE,IT,ECE,EEE,MECH,AIDS", "SQL,Python,Power BI,Problem Solving", "2026-12-08", "2026-12-01"),
            buildDrive("Cisco", "Network Consulting Engineer", "Dream", 13.0, 7.2, 65.0, 65.0, 0, 1, "CSE,IT,ECE,EEE", "Networking,Python,Linux,CCNA", "2026-12-15", "2026-12-09"),
            buildDrive("TCS Digital", "Digital Technology Specialist", "Dream", 7.5, 6.8, 60.0, 60.0, 0, 2, "CSE,IT,ECE,EEE,MECH,AIDS", "Java,Python,SQL,Full Stack", "2026-12-20", "2026-12-14"),
            buildDrive("Accenture", "Advanced Associate Software Engineer", "Core/Regular", 6.5, 6.5, 60.0, 60.0, 1, 2, "CSE,IT,ECE,EEE,MECH,AIDS", "Java,JavaScript,SQL", "2026-12-28", "2026-12-22"),
            buildDrive("Infosys", "Systems Engineer Specialist", "Core/Regular", 5.0, 6.0, 60.0, 60.0, 1, 3, "CSE,IT,ECE,EEE,MECH,AIDS", "Python,Java,DBMS", "2027-01-05", "2026-12-30")
        );
        companyRepository.saveAll(drives);
    }

    private CompanyDrive buildDrive(
        String name, String role, String tier, double lpa, double minCgpa,
        double t10, double t12, int maxAct, int maxHist,
        String branches, String skills, String driveDate, String deadline
    ) {
        CompanyDrive d = new CompanyDrive();
        d.setCompanyName(name);
        d.setRole(role);
        d.setTier(tier);
        d.setPackageLpa(lpa);
        d.setMinCgpa(minCgpa);
        d.setMinTenthPercentage(t10);
        d.setMinTwelfthPercentage(t12);
        d.setMaxActiveBacklogs(maxAct);
        d.setMaxHistoryBacklogs(maxHist);
        d.setEligibleBranches(branches);
        d.setRequiredSkills(skills);
        d.setDriveDate(driveDate);
        d.setRegistrationDeadline(deadline);
        d.setStatus("Upcoming");
        return d;
    }

    private void seedStudents() {
        if (studentRepository.count() > 0) return;

        record Template(
            String name, String gender, String dept, double cgpa, double tenth, double twelfth,
            int activeB, int histB, String skills, int proj, int intern, int cert,
            String status, String company, Double lpa
        ) {}

        List<Template> templates = List.of(
            new Template("Aarav Sharma", "Male", "CSE", 9.4, 92.5, 90.0, 0, 0, "Python,Data Structures,Algorithms,Machine Learning,Docker", 3, 2, 2, "Dream Placed", "Google", 28.5),
            new Template("Ananya Iyer", "Female", "CSE", 9.1, 88.0, 89.5, 0, 0, "Python,SQL,React,Data Structures,AWS", 2, 2, 3, "Dream Placed", "Microsoft", 24.0),
            new Template("Rohan Verma", "Male", "IT", 8.7, 85.0, 86.0, 0, 0, "Java,Spring Boot,MySQL,React,Docker", 3, 1, 2, "Unplaced", null, null),
            new Template("Sneha Reddy", "Female", "AIDS", 8.9, 91.0, 88.0, 0, 0, "Python,TensorFlow,Machine Learning,SQL,Data Structures", 2, 1, 2, "Unplaced", null, null),
            new Template("Aditya Patel", "Male", "ECE", 8.2, 82.0, 84.0, 0, 0, "C,Embedded Systems,Verilog,Python,Microcontrollers", 2, 1, 1, "Unplaced", null, null),
            new Template("Pooja Nair", "Female", "ECE", 7.9, 84.0, 80.0, 0, 0, "C++,Networking,Python,Linux,CCNA", 2, 1, 1, "Unplaced", null, null),
            new Template("Vikram Singh", "Male", "EEE", 7.6, 78.0, 75.0, 0, 1, "MATLAB,Python,Power Systems,SQL", 1, 0, 1, "Unplaced", null, null),
            new Template("Divya Joshi", "Female", "CSE", 8.5, 87.0, 85.0, 0, 0, "Python,SQL,Power BI,Problem Solving,Data Structures", 2, 2, 2, "Placed", "Deloitte", 10.5),
            new Template("Karthik Raja", "Male", "MECH", 7.1, 74.0, 72.0, 1, 2, "AutoCAD,SolidWorks,Python,ANSYS", 1, 1, 0, "Unplaced", null, null),
            new Template("Meera Kulkarni", "Female", "IT", 8.3, 86.0, 82.0, 0, 0, "JavaScript,React,Node.js,MongoDB,Python", 3, 1, 2, "Placed", "TCS Digital", 7.5),
            new Template("Rahul Deshmukh", "Male", "CSE", 6.8, 70.0, 68.0, 1, 1, "Java,SQL,HTML,CSS", 1, 0, 1, "Unplaced", null, null),
            new Template("Kavya Pillai", "Female", "AIDS", 8.6, 89.0, 87.0, 0, 0, "Python,Deep Learning,NLP,SQL,Tableau", 2, 1, 2, "Unplaced", null, null),
            new Template("Harish Kumar", "Male", "ECE", 7.4, 76.0, 74.0, 0, 1, "C,Microcontrollers,Python,VLSI", 1, 0, 1, "Unplaced", null, null),
            new Template("Swati Saxena", "Female", "CSE", 7.8, 80.0, 79.0, 0, 0, "Java,Data Structures,SQL,Spring Boot", 2, 1, 1, "Placed", "TCS Digital", 7.5),
            new Template("Arjun Gupta", "Male", "IT", 6.4, 68.0, 65.0, 2, 3, "HTML,CSS,JavaScript,Basic Python", 1, 0, 0, "Unplaced", null, null),
            new Template("Neha Rao", "Female", "EEE", 8.1, 83.0, 81.0, 0, 0, "Python,IoT,C,Embedded Systems", 2, 1, 2, "Unplaced", null, null),
            new Template("Sanjay Menon", "Male", "MECH", 6.2, 65.0, 62.0, 0, 1, "CAD,Manufacturing,Quality Control", 1, 0, 0, "Unplaced", null, null),
            new Template("Priya Sen", "Female", "CSE", 8.8, 90.0, 88.0, 0, 0, "Python,AWS,Linux,Data Structures,Kubernetes", 3, 2, 2, "Unplaced", null, null),
            new Template("Gaurav Chauhan", "Male", "AIDS", 7.7, 79.0, 77.0, 0, 0, "Python,Pandas,SQL,Power BI,Machine Learning", 2, 1, 1, "Unplaced", null, null),
            new Template("Nandini Bhatt", "Female", "IT", 7.5, 78.0, 76.0, 0, 1, "Python,Java,SQL,DBMS", 1, 1, 1, "Placed", "Accenture", 6.5)
        );

        Map<String, String> prefixMap = Map.of(
            "CSE", "21CS", "IT", "21IT", "ECE", "21EC",
            "EEE", "21EE", "MECH", "21ME", "AIDS", "21AD"
        );
        Map<String, Integer> counter = new HashMap<>();
        prefixMap.keySet().forEach(k -> counter.put(k, 1));

        List<Student> batch = new ArrayList<>();
        for (Template t : templates) {
            int num = counter.getOrDefault(t.dept(), 1);
            counter.put(t.dept(), num + 1);
            String roll = String.format("%s%03d", prefixMap.getOrDefault(t.dept(), "21ST"), num);
            String email = t.name().toLowerCase(Locale.ROOT).replace(" ", ".") + "." + t.dept().toLowerCase(Locale.ROOT) + "@campus.edu";

            Student s = new Student();
            s.setRollNumber(roll);
            s.setName(t.name());
            s.setEmail(email);
            s.setGender(t.gender());
            s.setDepartment(t.dept());
            s.setCgpa(t.cgpa());
            s.setTenthPercentage(t.tenth());
            s.setTwelfthPercentage(t.twelfth());
            s.setActiveBacklogs(t.activeB());
            s.setHistoryOfBacklogs(t.histB());
            s.setSkills(t.skills());
            s.setProjectsCount(t.proj());
            s.setInternshipsCount(t.intern());
            s.setCertificationsCount(t.cert());
            s.setPlacementStatus(t.status());
            s.setPlacedCompany(t.company());
            s.setPackageLpa(t.lpa());
            batch.add(s);
        }

        String[] surnames = {"Kapoor", "Nath", "Choudhury", "Bose", "Das", "Murthy", "Natarajan", "Ghosh", "Pandey", "Saxena"};
        String[] firstM = {"Varun", "Abhinav", "Nikhil", "Siddharth", "Manish", "Kunal", "Tushar", "Rajesh", "Aakash", "Chetan"};
        String[] firstF = {"Rashi", "Isha", "Shruti", "Tanvi", "Bhavna", "Shalini", "Aditi", "Pallavi", "Kiran", "Geeta"};
        String[] depts = {"CSE", "IT", "ECE", "EEE", "MECH", "AIDS"};

        for (int idx = 0; idx < 35; idx++) {
            boolean isFemale = idx % 2 == 1;
            String name = (isFemale ? firstF[idx % firstF.length] : firstM[idx % firstM.length]) + " " + surnames[idx % surnames.length];
            String dept = depts[idx % depts.length];
            int num = counter.getOrDefault(dept, 1);
            counter.put(dept, num + 1);
            String roll = String.format("%s%03d", prefixMap.getOrDefault(dept, "21ST"), num);
            String email = name.toLowerCase(Locale.ROOT).replace(" ", ".") + "." + (idx + 20) + "@campus.edu";

            double cgpa = Math.round((6.0 + (idx * 0.11) % 3.9) * 100.0) / 100.0;
            double tenth = Math.round((65.0 + (idx * 0.9) % 30.0) * 10.0) / 10.0;
            double twelfth = Math.round((62.0 + (idx * 0.85) % 32.0) * 10.0) / 10.0;
            int actB = (idx % 7 == 0) ? 1 : (idx % 19 == 0 ? 2 : 0);
            int histB = actB + (idx % 5 == 0 ? 1 : 0);
            String skills = (dept.equals("CSE") || dept.equals("IT") || dept.equals("AIDS"))
                ? "Java,Spring Boot,Python,SQL,Data Structures"
                : "C,Embedded Systems,MATLAB,Python";

            Student s = new Student();
            s.setRollNumber(roll);
            s.setName(name);
            s.setEmail(email);
            s.setGender(isFemale ? "Female" : "Male");
            s.setDepartment(dept);
            s.setCgpa(cgpa);
            s.setTenthPercentage(tenth);
            s.setTwelfthPercentage(twelfth);
            s.setActiveBacklogs(actB);
            s.setHistoryOfBacklogs(histB);
            s.setSkills(skills);
            s.setProjectsCount(idx % 4);
            s.setInternshipsCount(idx % 3 == 0 ? 1 : 0);
            s.setCertificationsCount(idx % 3);
            s.setPlacementStatus("Unplaced");
            batch.add(s);
        }

        studentRepository.saveAll(batch);
    }

    private void seedAdmin() {
        if (userRepository.count() > 0) return;
        User admin = new User();
        admin.setEmail("admin@campus.edu");
        admin.setName("Prof. Rajesh Varma");
        admin.setRole("admin");
        admin.setPasswordHash(passwordEncoder.encode("admin123"));
        admin.setStudentId(null);
        userRepository.save(admin);
    }

    private void seedApplications() {
        if (applicationRepository.count() > 0) return;
        Optional<Student> first = studentRepository.findByRollNumberIgnoreCase("21CS001");
        Optional<CompanyDrive> google = companyRepository.findFirstByCompanyNameIgnoreCase("Google");
        Optional<CompanyDrive> msft = companyRepository.findFirstByCompanyNameIgnoreCase("Microsoft");

        if (first.isPresent() && google.isPresent()) {
            DriveApplication a1 = new DriveApplication();
            a1.setStudentId(first.get().getId());
            a1.setCompanyDriveId(google.get().getId());
            a1.setStatus("Selected");
            a1.setNotes("Cleared all 4 DSA & System Design rounds");
            a1.setAppliedAt(LocalDateTime.now().minusDays(5));
            a1.setUpdatedAt(LocalDateTime.now().minusDays(1));
            applicationRepository.save(a1);
        }
        if (first.isPresent() && msft.isPresent()) {
            DriveApplication a2 = new DriveApplication();
            a2.setStudentId(first.get().getId());
            a2.setCompanyDriveId(msft.get().getId());
            a2.setStatus("Interview Scheduled");
            a2.setNotes("Final AA round scheduled for next week");
            a2.setAppliedAt(LocalDateTime.now().minusDays(3));
            a2.setUpdatedAt(LocalDateTime.now().minusDays(1));
            applicationRepository.save(a2);
        }
    }
}
