package com.leavemanagement.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeaveRequestDTO {

    private Long id;

    @NotNull(message = "Leave type is required")
    private Long leaveTypeId;

    private String leaveTypeName;

    @NotNull(message = "Start date is required")
    private LocalDate startDate;

    @NotNull(message = "End date is required")
    private LocalDate endDate;

    private Double numberOfDays;

    private Boolean isHalfDay;

    private String halfDayType;

    private String reason;

    private String status;

    private Long employeeId;

    private String employeeName;

    private String departmentName;

    private String approvedByName;

    private String rejectionReason;

    private String createdAt;
}
