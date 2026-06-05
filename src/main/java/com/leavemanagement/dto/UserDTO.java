package com.leavemanagement.dto;

import com.leavemanagement.model.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserDTO {

    private Long id;

    @NotBlank(message = "First name is required")
    private String firstName;

    @NotBlank(message = "Last name is required")
    private String lastName;

    @Email(message = "Please provide a valid email")
    @NotBlank(message = "Email is required")
    private String email;

    private String phoneNumber;

    private String employeeId;

    private Role role;

    private Long departmentId;

    private String departmentName;

    private Long managerId;

    private String managerName;

    private Boolean isActive;

    private Boolean isVerified;
}
