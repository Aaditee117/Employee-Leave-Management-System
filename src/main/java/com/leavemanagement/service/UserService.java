package com.leavemanagement.service;

import com.leavemanagement.dto.RegistrationDTO;
import com.leavemanagement.dto.UserDTO;
import com.leavemanagement.model.User;
import com.leavemanagement.model.enums.Role;

import java.util.List;
import java.util.Optional;

public interface UserService {

    User register(RegistrationDTO registrationDTO);

    Optional<User> findByEmail(String email);

    Optional<User> findById(Long id);

    User save(User user);

    void verifyUser(String email);

    List<User> findAll();

    List<User> findByRole(Role role);

    List<User> findByDepartmentId(Long departmentId);

    List<User> findActiveEmployeesByDepartment(Long departmentId);

    List<User> findSubordinates(Long managerId);

    UserDTO convertToDTO(User user);

    User convertToEntity(UserDTO userDTO);

    void updateUser(UserDTO userDTO);

    void deleteUser(Long id);

    void toggleUserStatus(Long id);

    boolean existsByEmail(String email);

    long getTotalEmployeeCount();

    long getActiveEmployeeCount();
}
