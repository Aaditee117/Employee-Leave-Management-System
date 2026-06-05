package com.leavemanagement.controller;

import com.leavemanagement.dto.*;
import com.leavemanagement.model.*;
import com.leavemanagement.model.enums.Role;
import com.leavemanagement.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.Year;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
@Slf4j
public class AdminController {

    private final UserService userService;
    private final DepartmentService departmentService;
    private final LeaveTypeService leaveTypeService;
    private final LeaveService leaveService;

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal User principal, Model model) {
        // Fetch fresh user from database to avoid lazy loading issues
        User user = userService.findById(principal.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        // Statistics
        long totalEmployees = userService.getTotalEmployeeCount();
        long activeEmployees = userService.getActiveEmployeeCount();
        long totalDepartments = departmentService.getTotalCount();
        long pendingRequests = leaveService.getPendingRequestsCount();

        model.addAttribute("user", userService.convertToDTO(user));
        model.addAttribute("totalEmployees", totalEmployees);
        model.addAttribute("activeEmployees", activeEmployees);
        model.addAttribute("totalDepartments", totalDepartments);
        model.addAttribute("pendingRequests", pendingRequests);

        // Recent pending requests
        List<LeaveRequest> recentPending = leaveService.findAllPending().stream()
                .limit(5)
                .collect(Collectors.toList());
        model.addAttribute("recentPendingRequests", recentPending.stream()
                .map(leaveService::convertToDTO)
                .collect(Collectors.toList()));

        return "admin/dashboard";
    }

    // ==================== Employee Management ====================

    @GetMapping("/employees")
    public String listEmployees(Model model) {
        List<User> employees = userService.findAll();
        List<UserDTO> employeeDTOs = employees.stream()
                .map(userService::convertToDTO)
                .collect(Collectors.toList());

        model.addAttribute("employees", employeeDTOs);
        return "admin/employees";
    }

    @GetMapping("/employees/add")
    public String showAddEmployeeForm(Model model) {
        model.addAttribute("userDTO", new UserDTO());
        model.addAttribute("departments", departmentService.findAllActive());
        model.addAttribute("managers", userService.findByRole(Role.MANAGER));
        model.addAttribute("roles", Role.values());
        return "admin/employee-form";
    }

    @PostMapping("/employees/add")
    public String addEmployee(@Valid @ModelAttribute("userDTO") UserDTO userDTO,
                             BindingResult result,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("departments", departmentService.findAllActive());
            model.addAttribute("managers", userService.findByRole(Role.MANAGER));
            model.addAttribute("roles", Role.values());
            return "admin/employee-form";
        }

        try {
            RegistrationDTO registrationDTO = RegistrationDTO.builder()
                    .firstName(userDTO.getFirstName())
                    .lastName(userDTO.getLastName())
                    .email(userDTO.getEmail())
                    .phoneNumber(userDTO.getPhoneNumber())
                    .departmentId(userDTO.getDepartmentId())
                    .build();

            User savedUser = userService.register(registrationDTO);
            
            // Update role if not EMPLOYEE
            if (userDTO.getRole() != null && userDTO.getRole() != Role.EMPLOYEE) {
                savedUser.setRole(userDTO.getRole());
                savedUser.setIsVerified(true); // Admin-created users are pre-verified
                userService.save(savedUser);
            } else {
                savedUser.setIsVerified(true);
                userService.save(savedUser);
            }

            redirectAttributes.addFlashAttribute("success", "Employee added successfully");
            return "redirect:/admin/employees";

        } catch (Exception e) {
            log.error("Error adding employee", e);
            model.addAttribute("error", e.getMessage());
            model.addAttribute("departments", departmentService.findAllActive());
            model.addAttribute("managers", userService.findByRole(Role.MANAGER));
            model.addAttribute("roles", Role.values());
            return "admin/employee-form";
        }
    }

    @GetMapping("/employees/edit/{id}")
    public String showEditEmployeeForm(@PathVariable Long id, Model model) {
        User user = userService.findById(id)
                .orElseThrow(() -> new RuntimeException("Employee not found"));
        
        model.addAttribute("userDTO", userService.convertToDTO(user));
        model.addAttribute("departments", departmentService.findAllActive());
        model.addAttribute("managers", userService.findByRole(Role.MANAGER));
        model.addAttribute("roles", Role.values());
        model.addAttribute("isEdit", true);
        
        return "admin/employee-form";
    }

    @PostMapping("/employees/edit/{id}")
    public String updateEmployee(@PathVariable Long id,
                                @Valid @ModelAttribute("userDTO") UserDTO userDTO,
                                BindingResult result,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("departments", departmentService.findAllActive());
            model.addAttribute("managers", userService.findByRole(Role.MANAGER));
            model.addAttribute("roles", Role.values());
            model.addAttribute("isEdit", true);
            return "admin/employee-form";
        }

        try {
            userDTO.setId(id);
            userService.updateUser(userDTO);
            redirectAttributes.addFlashAttribute("success", "Employee updated successfully");
            return "redirect:/admin/employees";

        } catch (Exception e) {
            log.error("Error updating employee", e);
            model.addAttribute("error", e.getMessage());
            model.addAttribute("departments", departmentService.findAllActive());
            model.addAttribute("managers", userService.findByRole(Role.MANAGER));
            model.addAttribute("roles", Role.values());
            model.addAttribute("isEdit", true);
            return "admin/employee-form";
        }
    }

    @PostMapping("/employees/toggle-status/{id}")
    public String toggleEmployeeStatus(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            userService.toggleUserStatus(id);
            redirectAttributes.addFlashAttribute("success", "Employee status updated");
        } catch (Exception e) {
            log.error("Error toggling employee status", e);
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/employees";
    }

    // ==================== Department Management ====================

    @GetMapping("/departments")
    public String listDepartments(Model model) {
        List<Department> departments = departmentService.findAll();
        List<DepartmentDTO> departmentDTOs = departments.stream()
                .map(departmentService::convertToDTO)
                .collect(Collectors.toList());

        model.addAttribute("departments", departmentDTOs);
        return "admin/departments";
    }

    @GetMapping("/departments/add")
    public String showAddDepartmentForm(Model model) {
        model.addAttribute("departmentDTO", new DepartmentDTO());
        model.addAttribute("managers", userService.findByRole(Role.MANAGER));
        return "admin/department-form";
    }

    @PostMapping("/departments/add")
    public String addDepartment(@Valid @ModelAttribute("departmentDTO") DepartmentDTO departmentDTO,
                               BindingResult result,
                               Model model,
                               RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("managers", userService.findByRole(Role.MANAGER));
            return "admin/department-form";
        }

        try {
            departmentService.save(departmentDTO);
            redirectAttributes.addFlashAttribute("success", "Department added successfully");
            return "redirect:/admin/departments";

        } catch (Exception e) {
            log.error("Error adding department", e);
            model.addAttribute("error", e.getMessage());
            model.addAttribute("managers", userService.findByRole(Role.MANAGER));
            return "admin/department-form";
        }
    }

    @GetMapping("/departments/edit/{id}")
    public String showEditDepartmentForm(@PathVariable Long id, Model model) {
        Department department = departmentService.findById(id)
                .orElseThrow(() -> new RuntimeException("Department not found"));

        model.addAttribute("departmentDTO", departmentService.convertToDTO(department));
        model.addAttribute("managers", userService.findByRole(Role.MANAGER));
        model.addAttribute("isEdit", true);

        return "admin/department-form";
    }

    @PostMapping("/departments/edit/{id}")
    public String updateDepartment(@PathVariable Long id,
                                  @Valid @ModelAttribute("departmentDTO") DepartmentDTO departmentDTO,
                                  BindingResult result,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("managers", userService.findByRole(Role.MANAGER));
            model.addAttribute("isEdit", true);
            return "admin/department-form";
        }

        try {
            departmentDTO.setId(id);
            departmentService.update(departmentDTO);
            redirectAttributes.addFlashAttribute("success", "Department updated successfully");
            return "redirect:/admin/departments";

        } catch (Exception e) {
            log.error("Error updating department", e);
            model.addAttribute("error", e.getMessage());
            model.addAttribute("managers", userService.findByRole(Role.MANAGER));
            model.addAttribute("isEdit", true);
            return "admin/department-form";
        }
    }

    @PostMapping("/departments/toggle-status/{id}")
    public String toggleDepartmentStatus(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            departmentService.toggleStatus(id);
            redirectAttributes.addFlashAttribute("success", "Department status updated");
        } catch (Exception e) {
            log.error("Error toggling department status", e);
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/departments";
    }

    // ==================== Leave Type Management ====================

    @GetMapping("/leave-types")
    public String listLeaveTypes(Model model) {
        List<LeaveType> leaveTypes = leaveTypeService.findAll();
        List<LeaveTypeDTO> leaveTypeDTOs = leaveTypes.stream()
                .map(leaveTypeService::convertToDTO)
                .collect(Collectors.toList());

        model.addAttribute("leaveTypes", leaveTypeDTOs);
        return "admin/leave-types";
    }

    @GetMapping("/leave-types/add")
    public String showAddLeaveTypeForm(Model model) {
        model.addAttribute("leaveTypeDTO", new LeaveTypeDTO());
        return "admin/leave-type-form";
    }

    @PostMapping("/leave-types/add")
    public String addLeaveType(@Valid @ModelAttribute("leaveTypeDTO") LeaveTypeDTO leaveTypeDTO,
                              BindingResult result,
                              Model model,
                              RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            return "admin/leave-type-form";
        }

        try {
            leaveTypeService.save(leaveTypeDTO);
            redirectAttributes.addFlashAttribute("success", "Leave type added successfully");
            return "redirect:/admin/leave-types";

        } catch (Exception e) {
            log.error("Error adding leave type", e);
            model.addAttribute("error", e.getMessage());
            return "admin/leave-type-form";
        }
    }

    @GetMapping("/leave-types/edit/{id}")
    public String showEditLeaveTypeForm(@PathVariable Long id, Model model) {
        LeaveType leaveType = leaveTypeService.findById(id)
                .orElseThrow(() -> new RuntimeException("Leave type not found"));

        model.addAttribute("leaveTypeDTO", leaveTypeService.convertToDTO(leaveType));
        model.addAttribute("isEdit", true);

        return "admin/leave-type-form";
    }

    @PostMapping("/leave-types/edit/{id}")
    public String updateLeaveType(@PathVariable Long id,
                                 @Valid @ModelAttribute("leaveTypeDTO") LeaveTypeDTO leaveTypeDTO,
                                 BindingResult result,
                                 Model model,
                                 RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("isEdit", true);
            return "admin/leave-type-form";
        }

        try {
            leaveTypeDTO.setId(id);
            leaveTypeService.update(leaveTypeDTO);
            redirectAttributes.addFlashAttribute("success", "Leave type updated successfully");
            return "redirect:/admin/leave-types";

        } catch (Exception e) {
            log.error("Error updating leave type", e);
            model.addAttribute("error", e.getMessage());
            model.addAttribute("isEdit", true);
            return "admin/leave-type-form";
        }
    }

    @PostMapping("/leave-types/toggle-status/{id}")
    public String toggleLeaveTypeStatus(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            leaveTypeService.toggleStatus(id);
            redirectAttributes.addFlashAttribute("success", "Leave type status updated");
        } catch (Exception e) {
            log.error("Error toggling leave type status", e);
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/leave-types";
    }

    // ==================== Leave Requests Management ====================

    @GetMapping("/leave-requests")
    public String listAllLeaveRequests(@RequestParam(required = false) String status, Model model) {
        List<LeaveRequest> requests;
        
        if (status != null && !status.isEmpty()) {
            requests = leaveService.findAllPending(); // Simplified - in real app filter by status
        } else {
            requests = leaveService.findAllPending();
        }

        List<LeaveRequestDTO> requestDTOs = requests.stream()
                .map(leaveService::convertToDTO)
                .collect(Collectors.toList());

        model.addAttribute("requests", requestDTOs);
        return "admin/leave-requests";
    }

    @PostMapping("/leave-requests/approve/{id}")
    public String approveLeaveRequest(@PathVariable Long id,
                                       @AuthenticationPrincipal User principal,
                                       RedirectAttributes redirectAttributes) {
        try {
            User user = userService.findById(principal.getId())
                    .orElseThrow(() -> new RuntimeException("User not found"));
            leaveService.approveLeave(id, user);
            redirectAttributes.addFlashAttribute("success", "Leave request approved successfully");
        } catch (Exception e) {
            log.error("Error approving leave request", e);
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/leave-requests";
    }

    @PostMapping("/leave-requests/reject/{id}")
    public String rejectLeaveRequest(@PathVariable Long id,
                                      @RequestParam(required = false) String reason,
                                      @AuthenticationPrincipal User principal,
                                      RedirectAttributes redirectAttributes) {
        try {
            User user = userService.findById(principal.getId())
                    .orElseThrow(() -> new RuntimeException("User not found"));
            leaveService.rejectLeave(id, user, reason);
            redirectAttributes.addFlashAttribute("success", "Leave request rejected");
        } catch (Exception e) {
            log.error("Error rejecting leave request", e);
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/leave-requests";
    }

    // ==================== Reports ====================

    @GetMapping("/reports")
    public String reports(Model model) {
        int currentYear = Year.now().getValue();
        
        model.addAttribute("totalEmployees", userService.getTotalEmployeeCount());
        model.addAttribute("activeEmployees", userService.getActiveEmployeeCount());
        model.addAttribute("totalDepartments", departmentService.getTotalCount());
        model.addAttribute("activeDepartments", departmentService.getActiveCount());
        model.addAttribute("totalLeaveTypes", leaveTypeService.getTotalCount());
        model.addAttribute("pendingRequests", leaveService.getPendingRequestsCount());
        model.addAttribute("approvedToday", leaveService.getApprovedLeavesToday());
        model.addAttribute("leavesThisMonth", leaveService.getTotalLeavesThisMonth());
        
        return "admin/reports";
    }
}
