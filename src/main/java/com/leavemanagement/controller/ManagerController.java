package com.leavemanagement.controller;

import com.leavemanagement.dto.LeaveRequestDTO;
import com.leavemanagement.dto.UserDTO;
import com.leavemanagement.model.LeaveRequest;
import com.leavemanagement.model.User;
import com.leavemanagement.model.enums.LeaveStatus;
import com.leavemanagement.service.LeaveService;
import com.leavemanagement.service.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/manager")
@RequiredArgsConstructor
@Slf4j
public class ManagerController {

    private final UserService userService;
    private final LeaveService leaveService;

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal User principal, Model model) {
        // Fetch fresh user from database to avoid lazy loading issues
        User user = userService.findById(principal.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        Long departmentId = user.getDepartment() != null ? user.getDepartment().getId() : null;

        // Get pending requests count
        long pendingCount = departmentId != null 
                ? leaveService.getPendingRequestsCountByDepartment(departmentId)
                : 0;

        // Get team members
        List<User> teamMembers = departmentId != null 
                ? userService.findActiveEmployeesByDepartment(departmentId)
                : List.of();

        // Get employees on leave today
        List<LeaveRequest> onLeaveToday = departmentId != null
                ? leaveService.findEmployeesOnLeaveByDepartment(departmentId, LocalDate.now())
                : List.of();

        // Get recent pending requests
        List<LeaveRequest> pendingRequests = departmentId != null
                ? leaveService.findPendingByDepartment(departmentId).stream().limit(5).collect(Collectors.toList())
                : List.of();

        model.addAttribute("user", userService.convertToDTO(user));
        model.addAttribute("pendingCount", pendingCount);
        model.addAttribute("teamCount", teamMembers.size());
        model.addAttribute("onLeaveTodayCount", onLeaveToday.size());
        model.addAttribute("pendingRequests", pendingRequests.stream()
                .map(leaveService::convertToDTO)
                .collect(Collectors.toList()));
        model.addAttribute("onLeaveToday", onLeaveToday.stream()
                .map(leaveService::convertToDTO)
                .collect(Collectors.toList()));

        return "manager/dashboard";
    }

    @GetMapping("/pending-requests")
    public String pendingRequests(@AuthenticationPrincipal User principal, Model model) {
        // Fetch fresh user from database
        User user = userService.findById(principal.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        Long departmentId = user.getDepartment() != null ? user.getDepartment().getId() : null;

        List<LeaveRequest> requests = departmentId != null
                ? leaveService.findPendingByDepartment(departmentId)
                : List.of();

        List<LeaveRequestDTO> requestDTOs = requests.stream()
                .map(leaveService::convertToDTO)
                .collect(Collectors.toList());

        model.addAttribute("requests", requestDTOs);
        return "manager/pending-requests";
    }

    @GetMapping("/all-requests")
    public String allRequests(@AuthenticationPrincipal User principal,
                             @RequestParam(required = false) String status,
                             Model model) {
        User user = userService.findById(principal.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        Long departmentId = user.getDepartment() != null ? user.getDepartment().getId() : null;

        List<LeaveRequest> requests = departmentId != null
                ? leaveService.findByDepartment(departmentId)
                : List.of();

        // Filter by status if provided
        if (status != null && !status.isEmpty()) {
            LeaveStatus leaveStatus = LeaveStatus.valueOf(status);
            requests = requests.stream()
                    .filter(r -> r.getStatus() == leaveStatus)
                    .collect(Collectors.toList());
        }

        List<LeaveRequestDTO> requestDTOs = requests.stream()
                .map(leaveService::convertToDTO)
                .collect(Collectors.toList());

        model.addAttribute("requests", requestDTOs);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("statuses", LeaveStatus.values());

        return "manager/all-requests";
    }

    @PostMapping("/approve/{id}")
    public String approveLeave(@AuthenticationPrincipal User principal,
                              @PathVariable Long id,
                              RedirectAttributes redirectAttributes) {
        try {
            User user = userService.findById(principal.getId())
                    .orElseThrow(() -> new RuntimeException("User not found"));
            leaveService.approveLeave(id, user);
            redirectAttributes.addFlashAttribute("success", "Leave request approved successfully");
        } catch (Exception e) {
            log.error("Error approving leave", e);
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/manager/pending-requests";
    }

    @PostMapping("/reject/{id}")
    public String rejectLeave(@AuthenticationPrincipal User principal,
                             @PathVariable Long id,
                             @RequestParam(required = false) String reason,
                             RedirectAttributes redirectAttributes) {
        try {
            User user = userService.findById(principal.getId())
                    .orElseThrow(() -> new RuntimeException("User not found"));
            leaveService.rejectLeave(id, user, reason);
            redirectAttributes.addFlashAttribute("success", "Leave request rejected");
        } catch (Exception e) {
            log.error("Error rejecting leave", e);
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/manager/pending-requests";
    }

    @GetMapping("/team")
    public String teamOverview(@AuthenticationPrincipal User principal, Model model) {
        User user = userService.findById(principal.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        Long departmentId = user.getDepartment() != null ? user.getDepartment().getId() : null;

        List<User> teamMembers = departmentId != null
                ? userService.findActiveEmployeesByDepartment(departmentId)
                : List.of();

        List<UserDTO> teamDTOs = teamMembers.stream()
                .map(userService::convertToDTO)
                .collect(Collectors.toList());

        model.addAttribute("teamMembers", teamDTOs);
        model.addAttribute("departmentName", user.getDepartment() != null 
                ? user.getDepartment().getName() : "N/A");

        return "manager/team-overview";
    }

    @GetMapping("/team/{id}/leaves")
    public String employeeLeaves(@AuthenticationPrincipal User manager,
                                @PathVariable Long id,
                                Model model) {
        User employee = userService.findById(id)
                .orElseThrow(() -> new RuntimeException("Employee not found"));

        // Verify employee is in manager's department
        if (manager.getDepartment() == null || employee.getDepartment() == null
                || !manager.getDepartment().getId().equals(employee.getDepartment().getId())) {
            return "redirect:/manager/team";
        }

        List<LeaveRequest> requests = leaveService.findByEmployee(id);
        List<LeaveRequestDTO> requestDTOs = requests.stream()
                .map(leaveService::convertToDTO)
                .collect(Collectors.toList());

        model.addAttribute("employee", userService.convertToDTO(employee));
        model.addAttribute("requests", requestDTOs);

        return "manager/employee-leaves";
    }

    @GetMapping("/calendar")
    public String leaveCalendar(@AuthenticationPrincipal User user, Model model) {
        Long departmentId = user.getDepartment() != null ? user.getDepartment().getId() : null;
        
        model.addAttribute("departmentId", departmentId);
        return "manager/calendar";
    }
}
