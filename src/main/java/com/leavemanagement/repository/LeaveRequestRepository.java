package com.leavemanagement.repository;

import com.leavemanagement.model.LeaveRequest;
import com.leavemanagement.model.enums.LeaveStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface LeaveRequestRepository extends JpaRepository<LeaveRequest, Long> {

    List<LeaveRequest> findByEmployeeId(Long employeeId);

    List<LeaveRequest> findByEmployeeIdOrderByCreatedAtDesc(Long employeeId);

    List<LeaveRequest> findByEmployeeIdAndStatus(Long employeeId, LeaveStatus status);

    List<LeaveRequest> findByStatus(LeaveStatus status);

    @Query("SELECT lr FROM LeaveRequest lr WHERE lr.employee.department.id = :departmentId AND lr.status = :status ORDER BY lr.createdAt DESC")
    List<LeaveRequest> findByDepartmentAndStatus(@Param("departmentId") Long departmentId, @Param("status") LeaveStatus status);

    @Query("SELECT lr FROM LeaveRequest lr WHERE lr.employee.department.id = :departmentId ORDER BY lr.createdAt DESC")
    List<LeaveRequest> findByDepartmentId(@Param("departmentId") Long departmentId);

    @Query("SELECT lr FROM LeaveRequest lr WHERE lr.employee.id = :employeeId AND lr.status IN ('PENDING', 'APPROVED') " +
           "AND ((lr.startDate BETWEEN :startDate AND :endDate) OR (lr.endDate BETWEEN :startDate AND :endDate) " +
           "OR (lr.startDate <= :startDate AND lr.endDate >= :endDate))")
    List<LeaveRequest> findOverlappingLeaves(@Param("employeeId") Long employeeId, 
                                              @Param("startDate") LocalDate startDate, 
                                              @Param("endDate") LocalDate endDate);

    @Query("SELECT lr FROM LeaveRequest lr WHERE lr.employee.id = :employeeId " +
           "AND YEAR(lr.startDate) = :year ORDER BY lr.createdAt DESC")
    List<LeaveRequest> findByEmployeeIdAndYear(@Param("employeeId") Long employeeId, @Param("year") Integer year);

    @Query("SELECT COUNT(lr) FROM LeaveRequest lr WHERE lr.employee.department.id = :departmentId AND lr.status = 'PENDING'")
    Long countPendingByDepartment(@Param("departmentId") Long departmentId);

    @Query("SELECT COUNT(lr) FROM LeaveRequest lr WHERE lr.status = 'PENDING'")
    Long countAllPending();

    @Query("SELECT lr FROM LeaveRequest lr WHERE lr.startDate <= :date AND lr.endDate >= :date AND lr.status = 'APPROVED'")
    List<LeaveRequest> findEmployeesOnLeaveOnDate(@Param("date") LocalDate date);

    @Query("SELECT lr FROM LeaveRequest lr WHERE lr.employee.department.id = :departmentId " +
           "AND lr.startDate <= :date AND lr.endDate >= :date AND lr.status = 'APPROVED'")
    List<LeaveRequest> findEmployeesOnLeaveByDepartmentOnDate(@Param("departmentId") Long departmentId, @Param("date") LocalDate date);
}
