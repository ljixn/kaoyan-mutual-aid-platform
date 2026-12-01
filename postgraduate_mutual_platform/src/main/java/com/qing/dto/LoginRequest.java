package com.qing.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;

@Data
public class LoginRequest {
    @NotBlank @Size(max = 32) private String account;
    @NotBlank @Size(max = 72) private String password;
}
