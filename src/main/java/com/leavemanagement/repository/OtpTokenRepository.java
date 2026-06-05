package com.leavemanagement.repository;

import com.leavemanagement.model.OtpToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface OtpTokenRepository extends JpaRepository<OtpToken, Long> {

    Optional<OtpToken> findByEmailAndOtpTypeAndIsUsedFalse(String email, String otpType);

    Optional<OtpToken> findByEmailAndOtpAndOtpTypeAndIsUsedFalse(String email, String otp, String otpType);

    @Query("SELECT o FROM OtpToken o WHERE o.email = :email AND o.otpType = :otpType " +
           "AND o.isUsed = false AND o.expiresAt > :now ORDER BY o.createdAt DESC")
    Optional<OtpToken> findValidOtp(@Param("email") String email, 
                                     @Param("otpType") String otpType, 
                                     @Param("now") LocalDateTime now);

    @Modifying
    @Transactional
    @Query("DELETE FROM OtpToken o WHERE o.expiresAt < :now")
    void deleteExpiredTokens(@Param("now") LocalDateTime now);

    @Modifying
    @Transactional
    @Query("UPDATE OtpToken o SET o.isUsed = true WHERE o.email = :email AND o.otpType = :otpType")
    void invalidateAllOtps(@Param("email") String email, @Param("otpType") String otpType);
}
