package com.hotel.management.dto;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class LedgerRequest  {
    @NotBlank(message = "类别不能为空")
    @Size(max = 50, message = "类别长度不能超过50")
    private String category;

    @NotBlank(message = "项目名称不能为空")
    @Size(max = 100, message = "项目名称长度不能超过100")
    private String itemName;

    @NotNull(message = "金额不能为空")
    @DecimalMin(value = "0.01", message = "金额必须大于0")
    private BigDecimal amount;

    @NotNull(message = "交易日期不能为空")
    private LocalDate transactionDate;

    private String description;

    private String createdBy;

    private String ledgerType = "INCOME";
}
