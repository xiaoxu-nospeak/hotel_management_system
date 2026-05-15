package com.hotel.management.dto;

import com.hotel.management.enums.MemberLevel;
import jakarta.validation.constraints.*;
import lombok.Data;

@Data
public class GuestRequest {
    @NotBlank(message = "姓名不能为空")
    @Size(max = 100, message = "姓名长度不能超过100")
    private String name;

    @NotBlank(message = "电话不能为空")
    @Pattern(regexp = "^1[3-9]\\d{9}$", message = "手机号格式不正确")
    private String phone;

    @Email(message = "邮箱格式不正确")
    private String email;

    @Pattern(regexp = "(^\\d{15}$)|(^\\d{18}$)|(^\\d{17}(\\d|X|x)$)", message = "身份证号格式不正确")
    private String idCard;

    private MemberLevel memberLevel = MemberLevel.REGULAR;
}