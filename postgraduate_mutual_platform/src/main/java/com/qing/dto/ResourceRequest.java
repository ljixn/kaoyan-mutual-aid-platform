package com.qing.dto;

import lombok.Data;

import javax.validation.Valid;
import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.Max;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public final class ResourceRequest {

    private ResourceRequest() {
    }

    @Data
    public static class Ids {
        @NotEmpty @Size(max = 100) private List<@NotNull @Min(1) Long> ids;

        @com.fasterxml.jackson.annotation.JsonCreator
        public Ids(List<Long> ids) {
            this.ids = ids;
        }
    }

    @Data
    public static class Address {
        private Long id;
        @NotBlank @Size(max = 500) private String detailAddress;
        @NotBlank @Size(max = 32) private String userName;
        @NotBlank @Pattern(regexp = "1[0-9]{10}") private String phone;
        @Pattern(regexp = "是|否") private String isDefault = "否";
    }

    @Data
    public static class Cart {
        private Long id;
        @NotBlank @Pattern(regexp = "commodity|material") private String tableName;
        @NotNull @Min(1) private Long goodId;
        @NotNull @Min(1) @Max(999) private Integer quantity;
    }

    @Data
    public static class Checkout {
        @NotBlank @Pattern(regexp = "commodity|material") private String tableName;
        @NotNull @Min(1) private Long goodId;
        @NotNull @Min(1) @Max(999) private Integer quantity;
        @NotNull @Min(1) private Long addressId;
        @NotBlank @Size(min = 8, max = 64) @Pattern(regexp = "[A-Za-z0-9_-]+") private String idempotencyKey;
        private Boolean payNow = true;
    }

    @Data
    public static class OrderUpdate {
        @NotNull @Min(1) private Long id;
        private Long addressId;
        @Size(max = 16) private String status;
    }

    @Data
    public static class Order {
        private Long id;
        private String status;
    }

    @Data
    public static class Store {
        @NotNull @Min(1) private Long refid;
        @NotBlank @Pattern(regexp = "commodity|material") private String tableName;
    }

    @Data
    public static class Chat {
        private Long id;
        private Long userId;
        @Size(max = 5000) private String ask;
        @Size(max = 5000) private String reply;
    }

    @Data
    public static class Comment {
        @NotNull @Min(1) private Long refid;
        @NotBlank @Size(max = 5000) private String content;
    }

    @Data
    public static class Behavior {
        @NotNull @Min(1) private Long resourceId;
        @NotBlank @Pattern(regexp = "commodity|material|information|experience") private String resourceType;
        @NotBlank @Pattern(regexp = "view|collect|purchase") private String behaviorType;
        @Min(0) @Max(86400) private Integer duration;
    }

    @Data
    public static class Rating {
        @NotNull @Min(1) private Long resourceId;
        @NotBlank @Pattern(regexp = "commodity|material|information|experience") private String resourceType;
        @NotNull @Min(1) @Max(5) private Integer rating;
        @Size(max = 1000) private String comment;
    }

    @Data
    public static class Config {
        private Long id;
        @NotBlank @Pattern(regexp = "[A-Za-z][A-Za-z0-9_-]{1,64}") private String name;
        @NotBlank @Size(max = 2000) private String value;
    }
}
