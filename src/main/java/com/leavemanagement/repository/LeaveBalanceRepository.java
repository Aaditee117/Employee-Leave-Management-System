package com.leavemanagement.repository;

import com.leavemanagement.model.LeaveBalance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LeaveBalanceRepository extends JpaRepository<LeaveBalance, Long> {

    List<LeaveBalance> findByEmployeeId(Long employeeId);

    List<LeaveBalance> findByEmployeeIdAndYear(Long employeeId, Integer year);

    Optional<LeaveBalance> findByEmployeeIdAndLeaveTypeIdAndYear(Long employeeId, Long leaveTypeId, Integer year);

    @Query("SELECT lb FROM LeaveBalance lb WHERE lb.employee.id = :employeeId AND lb.year = :year AND lb.leaveType.isActive = true")
    List<LeaveBalance> findActiveBalancesByEmployeeAndYear(@Param("employeeId") Long employeeId, @Param("year") Integer year);

    @Query("SELECT SUM(lb.totalDays - lb.usedDays - lb.pendingDays) FROM LeaveBalance lb WHERE lb.employee.id = :employeeId AND lb.year = :year")
    Double getTotalAvailableDays(@Param("employeeId") Long employeeId, @Param("year") Integer year);

    boolean existsByEmployeeIdAndLeaveTypeIdAndYear(Long employeeId, Long leaveTypeId, Integer year);
}
