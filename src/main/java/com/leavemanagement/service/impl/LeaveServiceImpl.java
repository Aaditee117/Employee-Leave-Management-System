package com.leavemanagement.service.impl;

import com.leavemanagement.dto.LeaveBalanceDTO;
import com.leavemanagement.dto.LeaveRequestDTO;
import com.leavemanagement.model.*;
import com.leavemanagement.model.enums.LeaveStatus;
import com.leavemanagement.repository.*;
import com.leavemanagement.service.EmailService;
import com.leavemanagement.service.LeaveService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Year;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class LeaveServiceImpl implements LeaveService {

    private final LeaveRequestRepository leaveRequestRepository;
    private final LeaveBalanceRepository leaveBalanceRepository;
    private final LeaveTypeRepository leaveTypeRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd-MM-yyyy");

    @Override
    public LeaveRequest applyLeave(LeaveRequestDTO leaveRequestDTO, User employee) {
        // Validate leave type
        LeaveType leaveType = leaveTypeRepository.findById(leaveRequestDTO.getLeaveTypeId())
                .orElseThrow(() -> new RuntimeException("Leave type not found"));

        // Check for overlapping leaves
        if (hasOverlappingLeaves(employee.getId(), leaveRequestDTO.getStartDate(), leaveRequestDTO.getEndDate())) {
            throw new RuntimeException("You already have a leave request for this period");
        }

        // Calculate number of days
        LeaveRequest leaveRequest = LeaveRequest.builder()
                .employee(employee)
                .leaveType(leaveType)
                .startDate(leaveRequestDTO.getStartDate())
                .endDate(leaveRequestDTO.getEndDate())
                .isHalfDay(leaveRequestDTO.getIsHalfDay())
                .halfDayType(leaveRequestDTO.getHalfDayType())
                .reason(leaveRequestDTO.getReason())
                .status(LeaveStatus.PENDING)
                .build();

        leaveRequest.calculateNumberOfDays();

        // Check leave balance
        int year = leaveRequestDTO.getStartDate().getYear();
        LeaveBalance balance = getLeaveBalance(employee.getId(), leaveType.getId(), year);
        
        if (balance == null || balance.getAvailableDays() < leaveRequest.getNumberOfDays()) {
            throw new RuntimeException("Insufficient leave balance");
        }

        // Update pending days in balance
        balance.setPendingDays(balance.getPendingDays() + leaveRequest.getNumberOfDays());
        leaveBalanceRepository.save(balance);

        LeaveRequest savedRequest = leaveRequestRepository.save(leaveRequest);

        // Send notification to manager
        if (employee.getManager() != null) {
            emailService.sendLeaveApplicationEmail(
                    employee.getManager().getEmail(),
                    employee.getFullName(),
                    leaveType.getName(),
                    leaveRequestDTO.getStartDate().format(DATE_FORMATTER),
                    leaveRequestDTO.getEndDate().format(DATE_FORMATTER),
                    "PENDING"
            );
        }

        log.info("Leave request submitted by employee: {}", employee.getEmail());
        return savedRequest;
    }

    @Override
    public LeaveRequest approveLeave(Long requestId, User approver) {
        LeaveRequest request = leaveRequestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Leave request not found"));

        if (request.getStatus() != LeaveStatus.PENDING) {
            throw new RuntimeException("Leave request is not in pending status");
        }

        request.setStatus(LeaveStatus.APPROVED);
        request.setApprovedBy(approver);
        request.setApprovedAt(java.time.LocalDateTime.now());

        // Update leave balance - move from pending to used
        int year = request.getStartDate().getYear();
        LeaveBalance balance = getLeaveBalance(request.getEmployee().getId(), 
                request.getLeaveType().getId(), year);
        
        if (balance != null) {
            balance.setPendingDays(balance.getPendingDays() - request.getNumberOfDays());
            balance.setUsedDays(balance.getUsedDays() + request.getNumberOfDays());
            leaveBalanceRepository.save(balance);
        }

        LeaveRequest savedRequest = leaveRequestRepository.save(request);

        // Send notification to employee
        emailService.sendLeaveStatusEmail(
                request.getEmployee().getEmail(),
                request.getEmployee().getFullName(),
                request.getLeaveType().getName(),
                request.getStartDate().format(DATE_FORMATTER),
                request.getEndDate().format(DATE_FORMATTER),
                "APPROVED",
                null
        );

        log.info("Leave request {} approved by {}", requestId, approver.getEmail());
        return savedRequest;
    }

    @Override
    public LeaveRequest rejectLeave(Long requestId, User approver, String reason) {
        LeaveRequest request = leaveRequestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Leave request not found"));

        if (request.getStatus() != LeaveStatus.PENDING) {
            throw new RuntimeException("Leave request is not in pending status");
        }

        request.setStatus(LeaveStatus.REJECTED);
        request.setApprovedBy(approver);
        request.setApprovedAt(java.time.LocalDateTime.now());
        request.setRejectionReason(reason);

        // Restore leave balance - remove from pending
        int year = request.getStartDate().getYear();
        LeaveBalance balance = getLeaveBalance(request.getEmployee().getId(), 
                request.getLeaveType().getId(), year);
        
        if (balance != null) {
            balance.setPendingDays(balance.getPendingDays() - request.getNumberOfDays());
            leaveBalanceRepository.save(balance);
        }

        LeaveRequest savedRequest = leaveRequestRepository.save(request);

        // Send notification to employee
        emailService.sendLeaveStatusEmail(
                request.getEmployee().getEmail(),
                request.getEmployee().getFullName(),
                request.getLeaveType().getName(),
                request.getStartDate().format(DATE_FORMATTER),
                request.getEndDate().format(DATE_FORMATTER),
                "REJECTED",
                reason
        );

        log.info("Leave request {} rejected by {}", requestId, approver.getEmail());
        return savedRequest;
    }

    @Override
    public LeaveRequest cancelLeave(Long requestId, User employee) {
        LeaveRequest request = leaveRequestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Leave request not found"));

        if (!request.getEmployee().getId().equals(employee.getId())) {
            throw new RuntimeException("You can only cancel your own leave requests");
        }

        if (request.getStatus() != LeaveStatus.PENDING && request.getStatus() != LeaveStatus.APPROVED) {
            throw new RuntimeException("Cannot cancel this leave request");
        }

        LeaveStatus previousStatus = request.getStatus();
        request.setStatus(LeaveStatus.CANCELLED);

        // Restore leave balance
        int year = request.getStartDate().getYear();
        LeaveBalance balance = getLeaveBalance(employee.getId(), 
                request.getLeaveType().getId(), year);
        
        if (balance != null) {
            if (previousStatus == LeaveStatus.PENDING) {
                balance.setPendingDays(balance.getPendingDays() - request.getNumberOfDays());
            } else if (previousStatus == LeaveStatus.APPROVED) {
                balance.setUsedDays(balance.getUsedDays() - request.getNumberOfDays());
            }
            leaveBalanceRepository.save(balance);
        }

        log.info("Leave request {} cancelled by employee {}", requestId, employee.getEmail());
        return leaveRequestRepository.save(request);
    }

    @Override
    public LeaveRequest findById(Long id) {
        return leaveRequestRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Leave request not found"));
    }

    @Override
    public List<LeaveRequest> findByEmployee(Long employeeId) {
        return leaveRequestRepository.findByEmployeeIdOrderByCreatedAtDesc(employeeId);
    }

    @Override
    public List<LeaveRequest> findByEmployeeAndYear(Long employeeId, Integer year) {
        return leaveRequestRepository.findByEmployeeIdAndYear(employeeId, year);
    }

    @Override
    public List<LeaveRequest> findByDepartment(Long departmentId) {
        return leaveRequestRepository.findByDepartmentId(departmentId);
    }

    @Override
    public List<LeaveRequest> findPendingByDepartment(Long departmentId) {
        return leaveRequestRepository.findByDepartmentAndStatus(departmentId, LeaveStatus.PENDING);
    }

    @Override
    public List<LeaveRequest> findAllPending() {
        return leaveRequestRepository.findByStatus(LeaveStatus.PENDING);
    }

    @Override
    public List<LeaveRequest> findEmployeesOnLeave(LocalDate date) {
        return leaveRequestRepository.findEmployeesOnLeaveOnDate(date);
    }

    @Override
    public List<LeaveRequest> findEmployeesOnLeaveByDepartment(Long departmentId, LocalDate date) {
        return leaveRequestRepository.findEmployeesOnLeaveByDepartmentOnDate(departmentId, date);
    }

    @Override
    public boolean hasOverlappingLeaves(Long employeeId, LocalDate startDate, LocalDate endDate) {
        List<LeaveRequest> overlapping = leaveRequestRepository.findOverlappingLeaves(employeeId, startDate, endDate);
        return !overlapping.isEmpty();
    }

    @Override
    public void initializeLeaveBalances(User employee, Integer year) {
        List<LeaveType> activeLeaveTypes = leaveTypeRepository.findByIsActiveTrue();
        
        for (LeaveType leaveType : activeLeaveTypes) {
            if (!leaveBalanceRepository.existsByEmployeeIdAndLeaveTypeIdAndYear(
                    employee.getId(), leaveType.getId(), year)) {
                
                LeaveBalance balance = LeaveBalance.builder()
                        .employee(employee)
                        .leaveType(leaveType)
                        .year(year)
                        .totalDays(leaveType.getDefaultDays().doubleValue())
                        .usedDays(0.0)
                        .pendingDays(0.0)
                        .carryForwardDays(0.0)
                        .build();
                
                leaveBalanceRepository.save(balance);
            }
        }
        
        log.info("Leave balances initialized for employee: {} for year: {}", employee.getEmail(), year);
    }

    @Override
    public List<LeaveBalance> getLeaveBalances(Long employeeId, Integer year) {
        return leaveBalanceRepository.findByEmployeeIdAndYear(employeeId, year);
    }

    @Override
    public LeaveBalance getLeaveBalance(Long employeeId, Long leaveTypeId, Integer year) {
        return leaveBalanceRepository.findByEmployeeIdAndLeaveTypeIdAndYear(employeeId, leaveTypeId, year)
                .orElse(null);
    }

    @Override
    public void updateLeaveBalance(Long employeeId, Long leaveTypeId, Integer year, Double days, boolean isDeduction) {
        LeaveBalance balance = getLeaveBalance(employeeId, leaveTypeId, year);
        if (balance != null) {
            if (isDeduction) {
                balance.setUsedDays(balance.getUsedDays() + days);
            } else {
                balance.setTotalDays(balance.getTotalDays() + days);
            }
            leaveBalanceRepository.save(balance);
        }
    }

    @Override
    public LeaveRequestDTO convertToDTO(LeaveRequest request) {
        return LeaveRequestDTO.builder()
                .id(request.getId())
                .leaveTypeId(request.getLeaveType().getId())
                .leaveTypeName(request.getLeaveType().getName())
                .startDate(request.getStartDate())
                .endDate(request.getEndDate())
                .numberOfDays(request.getNumberOfDays())
                .isHalfDay(request.getIsHalfDay())
                .halfDayType(request.getHalfDayType())
                .reason(request.getReason())
                .status(request.getStatus().name())
                .employeeId(request.getEmployee().getId())
                .employeeName(request.getEmployee().getFullName())
                .departmentName(request.getEmployee().getDepartment() != null 
                        ? request.getEmployee().getDepartment().getName() : null)
                .approvedByName(request.getApprovedBy() != null 
                        ? request.getApprovedBy().getFullName() : null)
                .rejectionReason(request.getRejectionReason())
                .createdAt(request.getCreatedAt() != null 
                        ? request.getCreatedAt().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm")) : null)
                .build();
    }

    @Override
    public LeaveBalanceDTO convertToDTO(LeaveBalance balance) {
        return LeaveBalanceDTO.builder()
                .id(balance.getId())
                .employeeId(balance.getEmployee().getId())
                .employeeName(balance.getEmployee().getFullName())
                .leaveTypeId(balance.getLeaveType().getId())
                .leaveTypeName(balance.getLeaveType().getName())
                .year(balance.getYear())
                .totalDays(balance.getTotalDays())
                .usedDays(balance.getUsedDays())
                .pendingDays(balance.getPendingDays())
                .availableDays(balance.getAvailableDays())
                .carryForwardDays(balance.getCarryForwardDays())
                .build();
    }

    @Override
    public long getPendingRequestsCount() {
        return leaveRequestRepository.countAllPending();
    }

    @Override
    public long getPendingRequestsCountByDepartment(Long departmentId) {
        return leaveRequestRepository.countPendingByDepartment(departmentId);
    }

    @Override
    public long getTotalLeavesThisMonth() {
        LocalDate now = LocalDate.now();
        return leaveRequestRepository.findByStatus(LeaveStatus.APPROVED).stream()
                .filter(lr -> lr.getStartDate().getMonth() == now.getMonth() 
                        && lr.getStartDate().getYear() == now.getYear())
                .count();
    }

    @Override
    public long getApprovedLeavesToday() {
        return leaveRequestRepository.findEmployeesOnLeaveOnDate(LocalDate.now()).size();
    }
}
