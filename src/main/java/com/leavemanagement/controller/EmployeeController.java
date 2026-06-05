package com.leavemanagement.controller;

import com.leavemanagement.dto.LeaveBalanceDTO;
import com.leavemanagement.dto.LeaveRequestDTO;
import com.leavemanagement.dto.UserDTO;
import com.leavemanagement.model.LeaveBalance;
import com.leavemanagement.model.LeaveRequest;
import com.leavemanagement.model.User;
import com.leavemanagement.service.LeaveService;
import com.leavemanagement.service.LeaveTypeService;
import com.leavemanagement.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.Year;
import java.util.List;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/employee")
@RequiredArgsConstructor
@Slf4j
public class EmployeeController {

    private final UserService userService;
    private final LeaveService leaveService;
    private final LeaveTypeService leaveTypeService;

    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal User principal, Model model) {
        // Fetch fresh user from database to avoid lazy loading issues
        User user = userService.findById(principal.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        int currentYear = Year.now().getValue();
        
        // Get leave balances
        List<LeaveBalance> balances = leaveService.getLeaveBalances(user.getId(), currentYear);
        List<LeaveBalanceDTO> balanceDTOs = balances.stream()
                .map(leaveService::convertToDTO)
                .collect(Collectors.toList());

        // Get recent leave requests
        List<LeaveRequest> recentRequests = leaveService.findByEmployee(user.getId())
                .stream()
                .limit(5)
                .collect(Collectors.toList());
        List<LeaveRequestDTO> requestDTOs = recentRequests.stream()
                .map(leaveService::convertToDTO)
                .collect(Collectors.toList());

        // Calculate statistics
        long pendingCount = recentRequests.stream()
                .filter(r -> r.getStatus().name().equals("PENDING"))
                .count();
        long approvedCount = recentRequests.stream()
                .filter(r -> r.getStatus().name().equals("APPROVED"))
                .count();

        model.addAttribute("user", userService.convertToDTO(user));
        model.addAttribute("balances", balanceDTOs);
        model.addAttribute("recentRequests", requestDTOs);
        model.addAttribute("pendingCount", pendingCount);
        model.addAttribute("approvedCount", approvedCount);
        model.addAttribute("currentYear", currentYear);
        
        // Add approval flow info
        String approverName = "N/A";
        if (user.getManager() != null) {
            approverName = user.getManager().getFirstName() + " " + user.getManager().getLastName();
        } else if (user.getDepartment() != null && user.getDepartment().getManager() != null) {
            approverName = user.getDepartment().getManager().getFirstName() + " " + user.getDepartment().getManager().getLastName();
        }
        model.addAttribute("approverName", approverName);
        model.addAttribute("departmentName", user.getDepartment() != null ? user.getDepartment().getName() : "N/A");

        return "employee/dashboard";
    }

    @GetMapping("/apply-leave")
    public String showApplyLeavePage(@AuthenticationPrincipal User principal, Model model) {
        User user = userService.findById(principal.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        int currentYear = Year.now().getValue();
        
        model.addAttribute("leaveRequestDTO", new LeaveRequestDTO());
        model.addAttribute("leaveTypes", leaveTypeService.findAllActive());
        model.addAttribute("balances", leaveService.getLeaveBalances(user.getId(), currentYear)
                .stream()
                .map(leaveService::convertToDTO)
                .collect(Collectors.toList()));
        model.addAttribute("minDate", LocalDate.now().toString());
        
        // Show approval flow info
        String approverName = "N/A";
        if (user.getManager() != null) {
            approverName = user.getManager().getFirstName() + " " + user.getManager().getLastName();
        } else if (user.getDepartment() != null && user.getDepartment().getManager() != null) {
            approverName = user.getDepartment().getManager().getFirstName() + " " + user.getDepartment().getManager().getLastName();
        }
        model.addAttribute("approverName", approverName);
        model.addAttribute("departmentName", user.getDepartment() != null ? user.getDepartment().getName() : "N/A");
        
        return "employee/apply-leave";
    }

    @PostMapping("/apply-leave")
    public String applyLeave(@AuthenticationPrincipal User principal,
                            @Valid @ModelAttribute("leaveRequestDTO") LeaveRequestDTO leaveRequestDTO,
                            BindingResult result,
                            Model model,
                            RedirectAttributes redirectAttributes) {
        User user = userService.findById(principal.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        
        if (result.hasErrors()) {
            model.addAttribute("leaveTypes", leaveTypeService.findAllActive());
            model.addAttribute("balances", leaveService.getLeaveBalances(user.getId(), Year.now().getValue())
                    .stream()
                    .map(leaveService::convertToDTO)
                    .collect(Collectors.toList()));
            return "employee/apply-leave";
        }

        try {
            // Validate dates
            if (leaveRequestDTO.getStartDate().isBefore(LocalDate.now())) {
                model.addAttribute("error", "Start date cannot be in the past");
                model.addAttribute("leaveTypes", leaveTypeService.findAllActive());
                return "employee/apply-leave";
            }

            if (leaveRequestDTO.getEndDate().isBefore(leaveRequestDTO.getStartDate())) {
                model.addAttribute("error", "End date cannot be before start date");
                model.addAttribute("leaveTypes", leaveTypeService.findAllActive());
                return "employee/apply-leave";
            }

            leaveService.applyLeave(leaveRequestDTO, user);
            redirectAttributes.addFlashAttribute("success", "Leave application submitted successfully!");
            return "redirect:/employee/leave-history";

        } catch (Exception e) {
            log.error("Error applying leave", e);
            model.addAttribute("error", e.getMessage());
            model.addAttribute("leaveTypes", leaveTypeService.findAllActive());
            model.addAttribute("balances", leaveService.getLeaveBalances(user.getId(), Year.now().getValue())
                    .stream()
                    .map(leaveService::convertToDTO)
                    .collect(Collectors.toList()));
            return "employee/apply-leave";
        }
    }

    @GetMapping("/leave-history")
    public String leaveHistory(@AuthenticationPrincipal User principal,
                               @RequestParam(required = false) Integer year,
                               Model model) {
        User user = userService.findById(principal.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        int selectedYear = year != null ? year : Year.now().getValue();
        
        List<LeaveRequest> requests = leaveService.findByEmployeeAndYear(user.getId(), selectedYear);
        List<LeaveRequestDTO> requestDTOs = requests.stream()
                .map(leaveService::convertToDTO)
                .collect(Collectors.toList());

        model.addAttribute("requests", requestDTOs);
        model.addAttribute("selectedYear", selectedYear);
        model.addAttribute("years", getYearOptions());
        
        return "employee/leave-history";
    }

    @GetMapping("/leave-balance")
    public String leaveBalance(@AuthenticationPrincipal User principal, Model model) {
        User user = userService.findById(principal.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        int currentYear = Year.now().getValue();
        
        List<LeaveBalance> balances = leaveService.getLeaveBalances(user.getId(), currentYear);
        List<LeaveBalanceDTO> balanceDTOs = balances.stream()
                .map(leaveService::convertToDTO)
                .collect(Collectors.toList());

        model.addAttribute("balances", balanceDTOs);
        model.addAttribute("currentYear", currentYear);
        
        return "employee/leave-balance";
    }

    @PostMapping("/cancel-leave/{id}")
    public String cancelLeave(@AuthenticationPrincipal User principal,
                             @PathVariable Long id,
                             RedirectAttributes redirectAttributes) {
        try {
            User user = userService.findById(principal.getId())
                    .orElseThrow(() -> new RuntimeException("User not found"));
            leaveService.cancelLeave(id, user);
            redirectAttributes.addFlashAttribute("success", "Leave request cancelled successfully");
        } catch (Exception e) {
            log.error("Error cancelling leave", e);
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/employee/leave-history";
    }

    @GetMapping("/profile")
    public String profile(@AuthenticationPrincipal User principal, Model model) {
        User user = userService.findById(principal.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        UserDTO userDTO = userService.convertToDTO(user);
        model.addAttribute("user", userDTO);
        return "employee/profile";
    }

    @GetMapping("/profile/edit")
    public String editProfile(@AuthenticationPrincipal User principal, Model model) {
        User user = userService.findById(principal.getId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        UserDTO userDTO = userService.convertToDTO(user);
        model.addAttribute("userDTO", userDTO);
        return "employee/edit-profile";
    }

    @PostMapping("/profile/edit")
    public String updateProfile(@AuthenticationPrincipal User principal,
                               @Valid @ModelAttribute("userDTO") UserDTO userDTO,
                               BindingResult result,
                               RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            return "employee/edit-profile";
        }

        try {
            // Only allow updating certain fields
            User currentUser = userService.findById(principal.getId())
                    .orElseThrow(() -> new RuntimeException("User not found"));
            
            currentUser.setFirstName(userDTO.getFirstName());
            currentUser.setLastName(userDTO.getLastName());
            currentUser.setPhoneNumber(userDTO.getPhoneNumber());
            
            userService.save(currentUser);
            redirectAttributes.addFlashAttribute("success", "Profile updated successfully");
            return "redirect:/employee/profile";

        } catch (Exception e) {
            log.error("Error updating profile", e);
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/employee/profile/edit";
        }
    }

    private List<Integer> getYearOptions() {
        int currentYear = Year.now().getValue();
        return List.of(currentYear - 2, currentYear - 1, currentYear, currentYear + 1);
    }
}
