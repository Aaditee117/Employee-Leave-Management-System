package com.leavemanagement.service;

public interface EmailService {

    void sendOtpEmail(String toEmail, String otp, String purpose);

    void sendLeaveApplicationEmail(String toEmail, String employeeName, String leaveType, 
                                    String startDate, String endDate, String status);

    void sendLeaveStatusEmail(String toEmail, String employeeName, String leaveType, 
                               String startDate, String endDate, String status, String remarks);

    void sendWelcomeEmail(String toEmail, String name);
}
