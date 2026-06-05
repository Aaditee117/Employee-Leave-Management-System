package com.leavemanagement.service.impl;

import com.leavemanagement.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:noreply@leavemanagement.com}")
    private String fromEmail;

    @Value("${app.name:Employee Leave Management System}")
    private String appName;

    @Override
    @Async
    public void sendOtpEmail(String toEmail, String otp, String purpose) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject(appName + " - Your OTP for " + purpose);
            message.setText(buildOtpEmailBody(otp, purpose));
            
            mailSender.send(message);
            log.info("OTP email sent successfully to: {}", toEmail);
        } catch (Exception e) {
            log.error("Failed to send OTP email to: {}", toEmail, e);
        }
    }

    @Override
    @Async
    public void sendLeaveApplicationEmail(String toEmail, String employeeName, String leaveType,
                                           String startDate, String endDate, String status) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject(appName + " - Leave Application " + status);
            message.setText(buildLeaveApplicationEmailBody(employeeName, leaveType, startDate, endDate, status));
            
            mailSender.send(message);
            log.info("Leave application email sent successfully to: {}", toEmail);
        } catch (Exception e) {
            log.error("Failed to send leave application email to: {}", toEmail, e);
        }
    }

    @Override
    @Async
    public void sendLeaveStatusEmail(String toEmail, String employeeName, String leaveType,
                                      String startDate, String endDate, String status, String remarks) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject(appName + " - Leave Request " + status);
            message.setText(buildLeaveStatusEmailBody(employeeName, leaveType, startDate, endDate, status, remarks));
            
            mailSender.send(message);
            log.info("Leave status email sent successfully to: {}", toEmail);
        } catch (Exception e) {
            log.error("Failed to send leave status email to: {}", toEmail, e);
        }
    }

    @Override
    @Async
    public void sendWelcomeEmail(String toEmail, String name) {
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromEmail);
            message.setTo(toEmail);
            message.setSubject("Welcome to " + appName);
            message.setText(buildWelcomeEmailBody(name));
            
            mailSender.send(message);
            log.info("Welcome email sent successfully to: {}", toEmail);
        } catch (Exception e) {
            log.error("Failed to send welcome email to: {}", toEmail, e);
        }
    }

    private String buildOtpEmailBody(String otp, String purpose) {
        return String.format("""
            Dear User,
            
            Your One-Time Password (OTP) for %s is:
            
            %s
            
            This OTP is valid for 10 minutes. Please do not share this OTP with anyone.
            
            If you did not request this OTP, please ignore this email.
            
            Best regards,
            %s Team
            """, purpose, otp, appName);
    }

    private String buildLeaveApplicationEmailBody(String employeeName, String leaveType,
                                                   String startDate, String endDate, String status) {
        return String.format("""
            Dear Manager,
            
            A new leave application has been submitted:
            
            Employee: %s
            Leave Type: %s
            Start Date: %s
            End Date: %s
            Status: %s
            
            Please log in to the system to review and take action.
            
            Best regards,
            %s Team
            """, employeeName, leaveType, startDate, endDate, status, appName);
    }

    private String buildLeaveStatusEmailBody(String employeeName, String leaveType,
                                              String startDate, String endDate, String status, String remarks) {
        String remarksSection = remarks != null && !remarks.isEmpty() 
                ? "\nRemarks: " + remarks + "\n" 
                : "";
        
        return String.format("""
            Dear %s,
            
            Your leave request has been %s.
            
            Leave Type: %s
            Start Date: %s
            End Date: %s
            Status: %s
            %s
            Please log in to the system for more details.
            
            Best regards,
            %s Team
            """, employeeName, status.toLowerCase(), leaveType, startDate, endDate, status, remarksSection, appName);
    }

    private String buildWelcomeEmailBody(String name) {
        return String.format("""
            Dear %s,
            
            Welcome to %s!
            
            Your account has been successfully created. You can now log in using your email 
            and request an OTP for authentication.
            
            Features available to you:
            - Apply for leaves
            - View leave balance
            - Track leave history
            - View your profile
            
            If you have any questions, please contact your administrator.
            
            Best regards,
            %s Team
            """, name, appName, appName);
    }
}
