package com.leavemanagement.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LeaveTypeDTO {

    private Long id;

    @NotBlank(message = "Leave type name is required")
    private String name;

    private String description;

    @NotNull(message = "Default days is required")
    private Integer defaultDays;

    private Boolean isPaid;

    private Boolean isCarryForward;

    private Integer maxCarryForwardDays;

    private Boolean isActive;
}
