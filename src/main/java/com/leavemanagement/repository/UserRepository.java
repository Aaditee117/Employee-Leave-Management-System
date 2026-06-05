package com.leavemanagement.repository;

import com.leavemanagement.model.User;
import com.leavemanagement.model.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    Optional<User> findByEmployeeId(String employeeId);

    boolean existsByEmail(String email);

    boolean existsByEmployeeId(String employeeId);

    List<User> findByRole(Role role);

    List<User> findByDepartmentId(Long departmentId);

    List<User> findByDepartmentIdAndRole(Long departmentId, Role role);

    List<User> findByManagerId(Long managerId);

    List<User> findByIsActiveTrue();

    @Query("SELECT u FROM User u WHERE u.department.id = :departmentId AND u.role = 'EMPLOYEE' AND u.isActive = true")
    List<User> findActiveEmployeesByDepartment(@Param("departmentId") Long departmentId);

    @Query("SELECT u FROM User u WHERE u.manager.id = :managerId AND u.isActive = true")
    List<User> findActiveSubordinates(@Param("managerId") Long managerId);

    @Query("SELECT COUNT(u) FROM User u WHERE u.department.id = :departmentId AND u.isActive = true")
    Long countActiveEmployeesByDepartment(@Param("departmentId") Long departmentId);
}
