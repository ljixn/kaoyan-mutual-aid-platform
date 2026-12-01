package com.qing.dto;

import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import javax.validation.constraints.Pattern;
import javax.validation.constraints.Size;

@Data
public class CategoryRequest {
    @NotNull(groups = Update.class) private Long id;
    @NotBlank(groups = Create.class) @Size(max = 64) private String categoryName;
    @Size(max = 1000) private String description;
    @Pattern(regexp = "|正常|禁用") private String status;

    public interface Create { }
    public interface Update { }
}
