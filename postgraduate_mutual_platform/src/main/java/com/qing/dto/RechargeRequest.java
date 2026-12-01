package com.qing.dto;

import lombok.Data;

import javax.validation.constraints.DecimalMax;
import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotNull;
import java.math.BigDecimal;

@Data
public class RechargeRequest {
    @NotNull
    @DecimalMin("0.01")
    @DecimalMax("1000.00")
    private BigDecimal amount;
}
