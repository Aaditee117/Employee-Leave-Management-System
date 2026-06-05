package com.leavemanagement.service;

import com.leavemanagement.model.OtpToken;

public interface OtpService {

    String generateOtp(String email, String otpType);

    boolean validateOtp(String email, String otp, String otpType);

    void invalidateOtp(String email, String otpType);

    OtpToken getValidOtp(String email, String otpType);

    void cleanupExpiredOtps();
}
