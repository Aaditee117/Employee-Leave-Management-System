package com.leavemanagement.service;

import com.leavemanagement.dto.LeaveTypeDTO;
import com.leavemanagement.model.LeaveType;

import java.util.List;
import java.util.Optional;

public interface LeaveTypeService {

    LeaveType save(LeaveTypeDTO leaveTypeDTO);

    LeaveType update(LeaveTypeDTO leaveTypeDTO);

    Optional<LeaveType> findById(Long id);

    List<LeaveType> findAll();

    List<LeaveType> findAllActive();

    void delete(Long id);

    void toggleStatus(Long id);

    boolean existsByName(String name);

    LeaveTypeDTO convertToDTO(LeaveType leaveType);

    long getTotalCount();

    long getActiveCount();
}
