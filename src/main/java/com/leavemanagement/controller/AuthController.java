package com.leavemanagement.controller;

import com.leavemanagement.dto.LoginDTO;
import com.leavemanagement.dto.RegistrationDTO;
import com.leavemanagement.model.User;
import com.leavemanagement.service.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@Slf4j
public class AuthController {

    private final UserService userService;
    private final OtpService otpService;
    private final EmailService emailService;
    private final DepartmentService departmentService;
    private final PasswordEncoder passwordEncoder;

    @GetMapping("/login")
    public String showLoginPage(Model model) {
        model.addAttribute("loginDTO", new LoginDTO());
        return "login";
    }

    @PostMapping("/login/password")
    public String loginWithPassword(@RequestParam String email,
                                    @RequestParam String password,
                                    HttpServletRequest request,
                                    RedirectAttributes redirectAttributes) {
        try {
            User user = userService.findByEmail(email).orElse(null);
            
            if (user == null) {
                redirectAttributes.addFlashAttribute("error", "Invalid email or password");
                return "redirect:/login";
            }
            
            if (!user.getIsActive()) {
                redirectAttributes.addFlashAttribute("error", "Your account is deactivated. Please contact admin.");
                return "redirect:/login";
            }
            
            if (!user.getIsVerified()) {
                redirectAttributes.addFlashAttribute("error", "Please verify your email first. Check your inbox for OTP.");
                return "redirect:/login";
            }
            
            // Check password
            if (user.getPasswordHash() == null || !passwordEncoder.matches(password, user.getPasswordHash())) {
                redirectAttributes.addFlashAttribute("error", "Invalid email or password");
                return "redirect:/login";
            }
            
            // Authenticate user
            HttpSession session = request.getSession();
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
            SecurityContext securityContext = SecurityContextHolder.createEmptyContext();
            securityContext.setAuthentication(authentication);
            SecurityContextHolder.setContext(securityContext);
            session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, securityContext);
            
            log.info("User {} logged in with password", email);
            return "redirect:/dashboard";
            
        } catch (Exception e) {
            log.error("Error during password login", e);
            redirectAttributes.addFlashAttribute("error", "Login failed. Please try again.");
            return "redirect:/login";
        }
    }

    @PostMapping("/login/request-otp")
    public String requestOtp(@RequestParam String email, 
                             RedirectAttributes redirectAttributes,
                             HttpSession session) {
        try {
            // Check if user exists
            User user = userService.findByEmail(email)
                    .orElse(null);

            if (user == null) {
                redirectAttributes.addFlashAttribute("error", "No account found with this email");
                return "redirect:/login";
            }

            if (!user.getIsActive()) {
                redirectAttributes.addFlashAttribute("error", "Your account is deactivated. Please contact admin.");
                return "redirect:/login";
            }

            // Generate and send OTP
            String otp = otpService.generateOtp(email, "LOGIN");
            emailService.sendOtpEmail(email, otp, "Login");

            session.setAttribute("loginEmail", email);
            redirectAttributes.addFlashAttribute("message", "OTP sent to your email");
            return "redirect:/verify-otp?type=login";

        } catch (Exception e) {
            log.error("Error requesting OTP", e);
            redirectAttributes.addFlashAttribute("error", "Failed to send OTP. Please try again.");
            return "redirect:/login";
        }
    }

    @GetMapping("/verify-otp")
    public String showVerifyOtpPage(@RequestParam(required = false) String type, 
                                     Model model, 
                                     HttpSession session) {
        String email = (String) session.getAttribute("loginEmail");
        if (email == null && !"register".equals(type)) {
            return "redirect:/login";
        }
        
        model.addAttribute("email", email);
        model.addAttribute("type", type != null ? type : "login");
        return "verify-otp";
    }

    @PostMapping("/verify-otp")
    public String verifyOtp(@RequestParam String otp,
                            @RequestParam String type,
                            HttpServletRequest request,
                            HttpServletResponse response,
                            RedirectAttributes redirectAttributes) {
        try {
            HttpSession session = request.getSession();
            String email = (String) session.getAttribute("loginEmail");
            
            if (email == null) {
                redirectAttributes.addFlashAttribute("error", "Session expired. Please login again.");
                return "redirect:/login";
            }

            String otpType = "register".equals(type) ? "REGISTRATION" : "LOGIN";
            
            if (!otpService.validateOtp(email, otp, otpType)) {
                redirectAttributes.addFlashAttribute("error", "Invalid or expired OTP");
                return "redirect:/verify-otp?type=" + type;
            }

            User user = userService.findByEmail(email)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            // Mark user as verified if this is registration
            if ("register".equals(type) && !user.getIsVerified()) {
                userService.verifyUser(email);
                user = userService.findByEmail(email).orElseThrow();
            }

            // Authenticate user and save security context to session
            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities());
            SecurityContext securityContext = SecurityContextHolder.createEmptyContext();
            securityContext.setAuthentication(authentication);
            SecurityContextHolder.setContext(securityContext);
            
            // Save security context to session
            session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, securityContext);

            // Clean up session
            session.removeAttribute("loginEmail");

            log.info("User {} logged in successfully", email);
            return "redirect:/dashboard";

        } catch (Exception e) {
            log.error("Error verifying OTP", e);
            redirectAttributes.addFlashAttribute("error", "Verification failed. Please try again.");
            return "redirect:/verify-otp?type=" + type;
        }
    }

    @GetMapping("/register")
    public String showRegisterPage(Model model) {
        model.addAttribute("registrationDTO", new RegistrationDTO());
        model.addAttribute("departments", departmentService.findAllActive());
        return "register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("registrationDTO") RegistrationDTO registrationDTO,
                          BindingResult result,
                          Model model,
                          HttpSession session,
                          RedirectAttributes redirectAttributes) {
        
        if (result.hasErrors()) {
            model.addAttribute("departments", departmentService.findAllActive());
            return "register";
        }

        try {
            // Check if email already exists
            if (userService.existsByEmail(registrationDTO.getEmail())) {
                model.addAttribute("error", "Email already registered");
                model.addAttribute("departments", departmentService.findAllActive());
                return "register";
            }

            // Register user
            User user = userService.register(registrationDTO);

            // Generate and send OTP for verification
            String otp = otpService.generateOtp(registrationDTO.getEmail(), "REGISTRATION");
            emailService.sendOtpEmail(registrationDTO.getEmail(), otp, "Registration Verification");

            session.setAttribute("loginEmail", registrationDTO.getEmail());
            redirectAttributes.addFlashAttribute("message", "Registration successful! Please verify your email with the OTP sent.");
            return "redirect:/verify-otp?type=register";

        } catch (Exception e) {
            log.error("Error during registration", e);
            model.addAttribute("error", "Registration failed: " + e.getMessage());
            model.addAttribute("departments", departmentService.findAllActive());
            return "register";
        }
    }

    @PostMapping("/resend-otp")
    public String resendOtp(@RequestParam String type,
                           HttpSession session,
                           RedirectAttributes redirectAttributes) {
        try {
            String email = (String) session.getAttribute("loginEmail");
            
            if (email == null) {
                return "redirect:/login";
            }

            String otpType = "register".equals(type) ? "REGISTRATION" : "LOGIN";
            String otp = otpService.generateOtp(email, otpType);
            emailService.sendOtpEmail(email, otp, "register".equals(type) ? "Registration Verification" : "Login");

            redirectAttributes.addFlashAttribute("message", "New OTP sent to your email");
            return "redirect:/verify-otp?type=" + type;

        } catch (Exception e) {
            log.error("Error resending OTP", e);
            redirectAttributes.addFlashAttribute("error", "Failed to resend OTP");
            return "redirect:/verify-otp?type=" + type;
        }
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        SecurityContextHolder.clearContext();
        session.invalidate();
        return "redirect:/login?logout";
    }
}
