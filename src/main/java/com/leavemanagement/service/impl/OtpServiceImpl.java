package com.leavemanagement.service.impl;

import com.leavemanagement.model.OtpToken;
import com.leavemanagement.repository.OtpTokenRepository;
import com.leavemanagement.service.OtpService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class OtpServiceImpl implements OtpService {

    private final OtpTokenRepository otpTokenRepository;
    private static final int OTP_LENGTH = 6;
    private static final int OTP_EXPIRY_MINUTES = 10;
    private static final SecureRandom random = new SecureRandom();

    @Override
    public String generateOtp(String email, String otpType) {
        // Invalidate any existing OTPs for this email and type
        otpTokenRepository.invalidateAllOtps(email, otpType);

        // Generate new OTP
        String otp = generateRandomOtp();

        // Save OTP token
        OtpToken otpToken = OtpToken.builder()
                .email(email)
                .otp(otp)
                .otpType(otpType)
                .expiresAt(LocalDateTime.now().plusMinutes(OTP_EXPIRY_MINUTES))
                .isUsed(false)
                .attempts(0)
                .build();

        otpTokenRepository.save(otpToken);
        log.info("OTP generated for email: {} and type: {}", email, otpType);

        return otp;
    }

    @Override
    public boolean validateOtp(String email, String otp, String otpType) {
        OtpToken otpToken = otpTokenRepository
                .findValidOtp(email, otpType, LocalDateTime.now())
                .orElse(null);

        if (otpToken == null) {
            log.warn("No valid OTP found for email: {} and type: {}", email, otpType);
            return false;
        }

        // Check attempts
        if (otpToken.getAttempts() >= 3) {
            log.warn("OTP max attempts exceeded for email: {}", email);
            otpToken.setIsUsed(true);
            otpTokenRepository.save(otpToken);
            return false;
        }

        // Increment attempts
        otpToken.setAttempts(otpToken.getAttempts() + 1);

        // Validate OTP
        if (otpToken.getOtp().equals(otp)) {
            otpToken.setIsUsed(true);
            otpTokenRepository.save(otpToken);
            log.info("OTP validated successfully for email: {}", email);
            return true;
        }

        otpTokenRepository.save(otpToken);
        log.warn("Invalid OTP attempt for email: {}", email);
        return false;
    }

    @Override
    public void invalidateOtp(String email, String otpType) {
        otpTokenRepository.invalidateAllOtps(email, otpType);
        log.info("OTPs invalidated for email: {} and type: {}", email, otpType);
    }

    @Override
    public OtpToken getValidOtp(String email, String otpType) {
        return otpTokenRepository.findValidOtp(email, otpType, LocalDateTime.now()).orElse(null);
    }

    @Override
    @Scheduled(fixedRate = 3600000) // Run every hour
    public void cleanupExpiredOtps() {
        otpTokenRepository.deleteExpiredTokens(LocalDateTime.now());
        log.info("Expired OTPs cleaned up");
    }

    private String generateRandomOtp() {
        StringBuilder otp = new StringBuilder();
        for (int i = 0; i < OTP_LENGTH; i++) {
            otp.append(random.nextInt(10));
        }
        return otp.toString();
    }
}
