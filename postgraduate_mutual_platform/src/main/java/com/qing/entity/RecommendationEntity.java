package com.qing.entity;

import com.baomidou.mybatisplus.annotations.TableId;
import com.baomidou.mybatisplus.annotations.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.util.Date;

/**
 * 推荐结果表
 */
@Data
@TableName("recommendation")
public class RecommendationEntity implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId
    private Long id;
    
    /**
     * 用户ID
     */
    private Long userId;
    
    /**
     * 推荐资源ID
     */
    private Long resourceId;
    
    /**
     * 资源类型：material, commodity, experience
     */
    private String resourceType;
    
    /**
     * 推荐分数
     */
    private Double score;
    
    /**
     * 推荐时间
     */
    @JsonFormat(locale="zh", timezone="GMT+8", pattern="yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat
    private Date recommendTime;
    
    /**
     * 推荐类型：collaborative, content, hybrid
     */
    private String recommendType;

    private String batchId;
    
    private String delFlag;
}
