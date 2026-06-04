package com.hotel.management.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class StaffRequest {
    @NotBlank(message = "用户名不能为空")
    @Size(min = 3, max = 50, message = "用户名长度 3-50 个字符")
    private String username;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 100, message = "密码长度 6-100 个字符")
    private String password;

    @NotBlank(message = "姓名不能为空")
    @Size(max = 100, message = "姓名最长 100 个字符")
    private String name;

    @NotBlank(message = "角色不能为空")
    @Pattern(regexp = "MANAGER|SUPERVISOR|RECEPTIONIST",
            message = "角色必须是 MANAGER / SUPERVISOR / RECEPTIONIST")
    private String role;

    @Size(max = 50, message = "部门最长 50 个字符")
    private String department;

    @Pattern(regexp = "^1[3-9]\\d{9}$|^$",
            message = "手机号格式不正确")
    private String phone;

    @Pattern(regexp = "^[\\w.-]+@[\\w.-]+\\.[a-zA-Z]{2,}$|^$",
            message = "邮箱格式不正确")
    private String email;

}
