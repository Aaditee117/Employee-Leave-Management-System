package com.leavemanagement.service.impl;

import com.leavemanagement.dto.RegistrationDTO;
import com.leavemanagement.dto.UserDTO;
import com.leavemanagement.model.Department;
import com.leavemanagement.model.User;
import com.leavemanagement.model.enums.Role;
import com.leavemanagement.repository.DepartmentRepository;
import com.leavemanagement.repository.UserRepository;
import com.leavemanagement.service.LeaveService;
import com.leavemanagement.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.Year;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final LeaveService leaveService;
    private final PasswordEncoder passwordEncoder;

    @Override
    public User register(RegistrationDTO registrationDTO) {
        if (userRepository.existsByEmail(registrationDTO.getEmail())) {
            throw new RuntimeException("Email already exists");
        }

        User user = User.builder()
                .firstName(registrationDTO.getFirstName())
                .lastName(registrationDTO.getLastName())
                .email(registrationDTO.getEmail())
                .passwordHash(passwordEncoder.encode(registrationDTO.getPassword()))
                .phoneNumber(registrationDTO.getPhoneNumber())
                .employeeId(generateEmployeeId())
                .role(Role.EMPLOYEE)
                .isActive(true)
                .isVerified(false)
                .build();

        if (registrationDTO.getDepartmentId() != null) {
            Department department = departmentRepository.findById(registrationDTO.getDepartmentId())
                    .orElseThrow(() -> new RuntimeException("Department not found"));
            user.setDepartment(department);
            
            // Set department manager as the employee's manager
            if (department.getManager() != null) {
                user.setManager(department.getManager());
            }
        }

        User savedUser = userRepository.save(user);
        
        // Initialize leave balances for the new employee
        leaveService.initializeLeaveBalances(savedUser, Year.now().getValue());

        return savedUser;
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    @Override
    public Optional<User> findById(Long id) {
        return userRepository.findById(id);
    }

    @Override
    public User save(User user) {
        return userRepository.save(user);
    }

    @Override
    public void verifyUser(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setIsVerified(true);
        userRepository.save(user);
    }

    @Override
    public List<User> findAll() {
        return userRepository.findAll();
    }

    @Override
    public List<User> findByRole(Role role) {
        return userRepository.findByRole(role);
    }

    @Override
    public List<User> findByDepartmentId(Long departmentId) {
        return userRepository.findByDepartmentId(departmentId);
    }

    @Override
    public List<User> findActiveEmployeesByDepartment(Long departmentId) {
        return userRepository.findActiveEmployeesByDepartment(departmentId);
    }

    @Override
    public List<User> findSubordinates(Long managerId) {
        return userRepository.findActiveSubordinates(managerId);
    }

    @Override
    public UserDTO convertToDTO(User user) {
        return UserDTO.builder()
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .email(user.getEmail())
                .phoneNumber(user.getPhoneNumber())
                .employeeId(user.getEmployeeId())
                .role(user.getRole())
                .departmentId(user.getDepartment() != null ? user.getDepartment().getId() : null)
                .departmentName(user.getDepartment() != null ? user.getDepartment().getName() : null)
                .managerId(user.getManager() != null ? user.getManager().getId() : null)
                .managerName(user.getManager() != null ? user.getManager().getFullName() : null)
                .isActive(user.getIsActive())
                .isVerified(user.getIsVerified())
                .build();
    }

    @Override
    public User convertToEntity(UserDTO userDTO) {
        User user = userRepository.findById(userDTO.getId())
                .orElse(new User());
        
        user.setFirstName(userDTO.getFirstName());
        user.setLastName(userDTO.getLastName());
        user.setEmail(userDTO.getEmail());
        user.setPhoneNumber(userDTO.getPhoneNumber());
        user.setRole(userDTO.getRole());
        user.setIsActive(userDTO.getIsActive());

        if (userDTO.getDepartmentId() != null) {
            Department department = departmentRepository.findById(userDTO.getDepartmentId())
                    .orElse(null);
            user.setDepartment(department);
        }

        if (userDTO.getManagerId() != null) {
            User manager = userRepository.findById(userDTO.getManagerId())
                    .orElse(null);
            user.setManager(manager);
        }

        return user;
    }

    @Override
    public void updateUser(UserDTO userDTO) {
        User existingUser = userRepository.findById(userDTO.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));

        existingUser.setFirstName(userDTO.getFirstName());
        existingUser.setLastName(userDTO.getLastName());
        existingUser.setPhoneNumber(userDTO.getPhoneNumber());
        existingUser.setRole(userDTO.getRole());

        if (userDTO.getDepartmentId() != null) {
            Department department = departmentRepository.findById(userDTO.getDepartmentId())
                    .orElseThrow(() -> new RuntimeException("Department not found"));
            existingUser.setDepartment(department);
        }

        if (userDTO.getManagerId() != null) {
            User manager = userRepository.findById(userDTO.getManagerId())
                    .orElseThrow(() -> new RuntimeException("Manager not found"));
            existingUser.setManager(manager);
        }

        userRepository.save(existingUser);
    }

    @Override
    public void deleteUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setIsActive(false);
        userRepository.save(user);
    }

    @Override
    public void toggleUserStatus(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
        user.setIsActive(!user.getIsActive());
        userRepository.save(user);
    }

    @Override
    public boolean existsByEmail(String email) {
        return userRepository.existsByEmail(email);
    }

    @Override
    public long getTotalEmployeeCount() {
        return userRepository.count();
    }

    @Override
    public long getActiveEmployeeCount() {
        return userRepository.findByIsActiveTrue().size();
    }

    private String generateEmployeeId() {
        return "EMP" + String.format("%06d", System.currentTimeMillis() % 1000000);
    }
}
