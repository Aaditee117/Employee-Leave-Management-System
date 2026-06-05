package com.leavemanagement.config;

import com.leavemanagement.dto.LeaveTypeDTO;
import com.leavemanagement.model.Department;
import com.leavemanagement.model.User;
import com.leavemanagement.model.enums.Role;
import com.leavemanagement.repository.DepartmentRepository;
import com.leavemanagement.repository.UserRepository;
import com.leavemanagement.service.LeaveService;
import com.leavemanagement.service.LeaveTypeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Year;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class DataInitializer {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final LeaveTypeService leaveTypeService;
    private final LeaveService leaveService;

    @Bean
    public CommandLineRunner initData() {
        return args -> {
            // Initialize leave types if not exists
            initLeaveTypes();
            
            // Initialize departments if not exists
            initDepartments();
            
            // Initialize admin user if not exists
            initAdminUser();
            
            log.info("Data initialization completed");
        };
    }

    private void initLeaveTypes() {
        if (leaveTypeService.getTotalCount() == 0) {
            log.info("Initializing leave types...");
            
            leaveTypeService.save(LeaveTypeDTO.builder()
                    .name("Casual Leave")
                    .description("For personal matters and emergencies")
                    .defaultDays(12)
                    .isPaid(true)
                    .isCarryForward(false)
                    .maxCarryForwardDays(0)
                    .build());

            leaveTypeService.save(LeaveTypeDTO.builder()
                    .name("Sick Leave")
                    .description("For medical reasons and health issues")
                    .defaultDays(10)
                    .isPaid(true)
                    .isCarryForward(false)
                    .maxCarryForwardDays(0)
                    .build());

            leaveTypeService.save(LeaveTypeDTO.builder()
                    .name("Privilege Leave")
                    .description("Earned leave that can be accumulated")
                    .defaultDays(15)
                    .isPaid(true)
                    .isCarryForward(true)
                    .maxCarryForwardDays(30)
                    .build());

            leaveTypeService.save(LeaveTypeDTO.builder()
                    .name("Maternity Leave")
                    .description("For female employees during pregnancy and post-delivery")
                    .defaultDays(180)
                    .isPaid(true)
                    .isCarryForward(false)
                    .maxCarryForwardDays(0)
                    .build());

            leaveTypeService.save(LeaveTypeDTO.builder()
                    .name("Paternity Leave")
                    .description("For male employees on the birth of their child")
                    .defaultDays(15)
                    .isPaid(true)
                    .isCarryForward(false)
                    .maxCarryForwardDays(0)
                    .build());

            log.info("Leave types initialized successfully");
        }
    }

    private void initDepartments() {
        if (departmentRepository.count() == 0) {
            log.info("Initializing departments...");
            
            departmentRepository.save(Department.builder()
                    .name("Engineering")
                    .description("Software Development and Engineering")
                    .isActive(true)
                    .build());

            departmentRepository.save(Department.builder()
                    .name("Human Resources")
                    .description("HR and People Operations")
                    .isActive(true)
                    .build());

            departmentRepository.save(Department.builder()
                    .name("Finance")
                    .description("Finance and Accounting")
                    .isActive(true)
                    .build());

            departmentRepository.save(Department.builder()
                    .name("Marketing")
                    .description("Marketing and Communications")
                    .isActive(true)
                    .build());

            departmentRepository.save(Department.builder()
                    .name("Operations")
                    .description("Business Operations")
                    .isActive(true)
                    .build());

            log.info("Departments initialized successfully");
        }
    }

    private void initAdminUser() {
        String adminEmail = "Aditeeagrawal1701@gmail.com";
        
        if (!userRepository.existsByEmail(adminEmail)) {
            log.info("Creating admin user...");
            
            User admin = User.builder()
                    .firstName("Aditee")
                    .lastName("Agrawal")
                    .email(adminEmail)
                    .employeeId("EMP000001")
                    .role(Role.ADMIN)
                    .isActive(true)
                    .isVerified(true)
                    .build();

            User savedAdmin = userRepository.save(admin);
            
            // Initialize leave balances for admin
            leaveService.initializeLeaveBalances(savedAdmin, Year.now().getValue());

            log.info("Admin user created with email: {}", adminEmail);
        }
    }
}
