package com.leavemanagement.service.impl;

import com.leavemanagement.dto.DepartmentDTO;
import com.leavemanagement.model.Department;
import com.leavemanagement.model.User;
import com.leavemanagement.repository.DepartmentRepository;
import com.leavemanagement.repository.UserRepository;
import com.leavemanagement.service.DepartmentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class DepartmentServiceImpl implements DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;

    @Override
    public Department save(DepartmentDTO departmentDTO) {
        if (departmentRepository.existsByName(departmentDTO.getName())) {
            throw new RuntimeException("Department with this name already exists");
        }

        Department department = Department.builder()
                .name(departmentDTO.getName())
                .description(departmentDTO.getDescription())
                .isActive(true)
                .build();

        if (departmentDTO.getManagerId() != null) {
            User manager = userRepository.findById(departmentDTO.getManagerId())
                    .orElseThrow(() -> new RuntimeException("Manager not found"));
            department.setManager(manager);
        }

        log.info("Department created: {}", departmentDTO.getName());
        return departmentRepository.save(department);
    }

    @Override
    public Department update(DepartmentDTO departmentDTO) {
        Department department = departmentRepository.findById(departmentDTO.getId())
                .orElseThrow(() -> new RuntimeException("Department not found"));

        // Check if name is being changed and new name already exists
        if (!department.getName().equals(departmentDTO.getName()) 
                && departmentRepository.existsByName(departmentDTO.getName())) {
            throw new RuntimeException("Department with this name already exists");
        }

        department.setName(departmentDTO.getName());
        department.setDescription(departmentDTO.getDescription());

        if (departmentDTO.getManagerId() != null) {
            User manager = userRepository.findById(departmentDTO.getManagerId())
                    .orElseThrow(() -> new RuntimeException("Manager not found"));
            department.setManager(manager);
        } else {
            department.setManager(null);
        }

        log.info("Department updated: {}", departmentDTO.getName());
        return departmentRepository.save(department);
    }

    @Override
    public Optional<Department> findById(Long id) {
        return departmentRepository.findById(id);
    }

    @Override
    public List<Department> findAll() {
        return departmentRepository.findAll();
    }

    @Override
    public List<Department> findAllActive() {
        return departmentRepository.findByIsActiveTrue();
    }

    @Override
    public void delete(Long id) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Department not found"));
        
        // Check if department has employees
        if (department.getEmployees() != null && !department.getEmployees().isEmpty()) {
            throw new RuntimeException("Cannot delete department with employees. Please reassign employees first.");
        }
        
        departmentRepository.delete(department);
        log.info("Department deleted: {}", department.getName());
    }

    @Override
    public void toggleStatus(Long id) {
        Department department = departmentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Department not found"));
        department.setIsActive(!department.getIsActive());
        departmentRepository.save(department);
        log.info("Department status toggled: {} - Active: {}", department.getName(), department.getIsActive());
    }

    @Override
    public boolean existsByName(String name) {
        return departmentRepository.existsByName(name);
    }

    @Override
    public DepartmentDTO convertToDTO(Department department) {
        Long employeeCount = userRepository.countActiveEmployeesByDepartment(department.getId());
        
        return DepartmentDTO.builder()
                .id(department.getId())
                .name(department.getName())
                .description(department.getDescription())
                .managerId(department.getManager() != null ? department.getManager().getId() : null)
                .managerName(department.getManager() != null ? department.getManager().getFullName() : null)
                .isActive(department.getIsActive())
                .employeeCount(employeeCount)
                .build();
    }

    @Override
    public long getTotalCount() {
        return departmentRepository.count();
    }

    @Override
    public long getActiveCount() {
        return departmentRepository.findByIsActiveTrue().size();
    }
}
