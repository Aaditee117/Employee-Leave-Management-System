package com.leavemanagement.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeaveBalanceDTO {

    private Long id;
    private Long employeeId;
    private String employeeName;
    private Long leaveTypeId;
    private String leaveTypeName;
    private Integer year;
    private Double totalDays;
    private Double usedDays;
    private Double pendingDays;
    private Double availableDays;
    private Double carryForwardDays;
}
