package com.qing.dto;

import lombok.Data;

import javax.validation.constraints.Email;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import java.math.BigDecimal;

public final class AccountDto {

    private AccountDto() {
    }

    @Data
    public static class StudentRegister {
        @NotBlank @Size(max = 32) private String userName;
        @NotBlank @Pattern(regexp = "[A-Za-z0-9_]{4,32}") private String account;
        @NotBlank @Size(min = 8, max = 72) private String password;
        @Size(max = 255) private String avatar;
        @Pattern(regexp = "|男|女") private String gender;
        @Size(max = 64) private String major;
        @Email @Size(max = 128) private String email;
        @Pattern(regexp = "|1[0-9]{10}") private String phone;
    }

    @Data
    public static class TeacherRegister {
        @NotBlank @Size(max = 32) private String userName;
        @NotBlank @Pattern(regexp = "[A-Za-z0-9_]{4,32}") private String account;
        @NotBlank @Size(min = 8, max = 72) private String password;
        @Size(max = 255) private String avatar;
        @Pattern(regexp = "|男|女") private String gender;
        @Size(max = 64) private String position;
        @Email @Size(max = 128) private String email;
        @Pattern(regexp = "|1[0-9]{10}") private String phone;
    }

    @Data
    public static class StudentUpdate {
        private Long id;
        @Size(max = 32) private String userName;
        @Size(max = 255) private String avatar;
        @Pattern(regexp = "|男|女") private String gender;
        @Size(max = 64) private String major;
        @Email @Size(max = 128) private String email;
        @Pattern(regexp = "|1[0-9]{10}") private String phone;
        private BigDecimal money;
        private String status;
    }

    @Data
    public static class TeacherUpdate {
        private Long id;
        @Size(max = 32) private String userName;
        @Size(max = 255) private String avatar;
        @Pattern(regexp = "|男|女") private String gender;
        @Size(max = 64) private String position;
        @Email @Size(max = 128) private String email;
        @Pattern(regexp = "|1[0-9]{10}") private String phone;
        private BigDecimal money;
        private String status;
    }

    @Data
    public static class AdminRegister {
        @NotBlank @Size(max = 32) private String userName;
        @NotBlank @Pattern(regexp = "[A-Za-z0-9_]{4,32}") private String account;
        @NotBlank @Size(min = 8, max = 72) private String password;
        @Email @Size(max = 128) private String email;
    }

    @Data
    public static class AdminUpdate {
        @Size(max = 32) private String userName;
        @Size(max = 255) private String avatar;
        @Pattern(regexp = "|男|女") private String gender;
        @Email @Size(max = 128) private String email;
        @Pattern(regexp = "|1[0-9]{10}") private String phone;
    }
}
