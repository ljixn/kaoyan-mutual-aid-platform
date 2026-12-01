package com.qing.dto;

import lombok.Data;

import javax.validation.constraints.DecimalMin;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Min;
import javax.validation.constraints.Size;
import java.math.BigDecimal;

public final class ContentRequest {

    private ContentRequest() {
    }

    @Data
    public static class Article {
        private Long id;
        @NotBlank @Size(max = 200) private String title;
        @NotBlank @Size(max = 64) private String categoryName;
        @Size(max = 255) private String picture;
        @Size(max = 100000) private String content;
        @Size(max = 32) private String status;
        @Size(max = 500) private String result;
    }

    @Data
    public static class Material {
        private Long id;
        @NotBlank @Size(max = 200) private String title;
        @NotBlank @Size(max = 64) private String categoryName;
        @Size(max = 255) private String picture;
        @Size(max = 100000) private String content;
        @Size(max = 2000) private String introduction;
        @NotNull @DecimalMin("0.0") private BigDecimal price;
        @NotNull @Min(0) private Integer stock;
        @Size(max = 32) private String status;
        @Size(max = 500) private String result;
    }

    @Data
    public static class Commodity {
        private Long id;
        @NotBlank @Size(max = 200) private String name;
        @NotBlank @Size(max = 64) private String categoryName;
        @Size(max = 255) private String picture;
        @NotNull @DecimalMin("0.0") private BigDecimal price;
        @NotNull @Min(0) private Integer stock;
        @Size(max = 5000) private String introduction;
        @Size(max = 32) private String status;
        @Size(max = 500) private String result;
    }

    @Data
    public static class Information {
        private Long id;
        @NotBlank @Size(max = 200) private String title;
        @NotBlank @Size(max = 64) private String categoryName;
        @Size(max = 255) private String picture;
        @Size(max = 100000) private String content;
    }

    @Data
    public static class Forum {
        private Long id;
        @Size(max = 200) private String title;
        @NotBlank @Size(max = 50000) private String content;
        private Long parentId;
    }
}
