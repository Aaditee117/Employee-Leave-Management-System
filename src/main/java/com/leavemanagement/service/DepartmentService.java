package com.leavemanagement.service;

import com.leavemanagement.dto.DepartmentDTO;
import com.leavemanagement.model.Department;

import java.util.List;
import java.util.Optional;

public interface DepartmentService {

    Department save(DepartmentDTO departmentDTO);

    Department update(DepartmentDTO departmentDTO);

    Optional<Department> findById(Long id);

    List<Department> findAll();

    List<Department> findAllActive();

    void delete(Long id);

    void toggleStatus(Long id);

    boolean existsByName(String name);

    DepartmentDTO convertToDTO(Department department);

    long getTotalCount();

    long getActiveCount();
}
