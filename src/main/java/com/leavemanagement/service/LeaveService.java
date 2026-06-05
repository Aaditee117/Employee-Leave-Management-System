package com.leavemanagement.service;

import com.leavemanagement.dto.LeaveBalanceDTO;
import com.leavemanagement.dto.LeaveRequestDTO;
import com.leavemanagement.model.LeaveBalance;
import com.leavemanagement.model.LeaveRequest;
import com.leavemanagement.model.User;

import java.time.LocalDate;
import java.util.List;

public interface LeaveService {

    // Leave Request operations
    LeaveRequest applyLeave(LeaveRequestDTO leaveRequestDTO, User employee);

    LeaveRequest approveLeave(Long requestId, User approver);

    LeaveRequest rejectLeave(Long requestId, User approver, String reason);

    LeaveRequest cancelLeave(Long requestId, User employee);

    LeaveRequest findById(Long id);

    List<LeaveRequest> findByEmployee(Long employeeId);

    List<LeaveRequest> findByEmployeeAndYear(Long employeeId, Integer year);

    List<LeaveRequest> findByDepartment(Long departmentId);

    List<LeaveRequest> findPendingByDepartment(Long departmentId);

    List<LeaveRequest> findAllPending();

    List<LeaveRequest> findEmployeesOnLeave(LocalDate date);

    List<LeaveRequest> findEmployeesOnLeaveByDepartment(Long departmentId, LocalDate date);

    boolean hasOverlappingLeaves(Long employeeId, LocalDate startDate, LocalDate endDate);

    // Leave Balance operations
    void initializeLeaveBalances(User employee, Integer year);

    List<LeaveBalance> getLeaveBalances(Long employeeId, Integer year);

    LeaveBalance getLeaveBalance(Long employeeId, Long leaveTypeId, Integer year);

    void updateLeaveBalance(Long employeeId, Long leaveTypeId, Integer year, Double days, boolean isDeduction);

    // DTO conversions
    LeaveRequestDTO convertToDTO(LeaveRequest leaveRequest);

    LeaveBalanceDTO convertToDTO(LeaveBalance leaveBalance);

    // Statistics
    long getPendingRequestsCount();

    long getPendingRequestsCountByDepartment(Long departmentId);

    long getTotalLeavesThisMonth();

    long getApprovedLeavesToday();
}
