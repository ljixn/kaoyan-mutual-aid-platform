package com.qing.entity;

import com.baomidou.mybatisplus.annotations.TableId;
import com.baomidou.mybatisplus.annotations.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.util.Date;

/**
 * 用户评分表
 */
@Data
@TableName("user_rating")
public class UserRatingEntity implements Serializable {
    private static final long serialVersionUID = 1L;

    @TableId
    private Long id;
    
    /**
     * 用户ID
     */
    private Long userId;
    
    /**
     * 资源ID
     */
    private Long resourceId;
    
    /**
     * 资源类型：material, commodity, experience
     */
    private String resourceType;
    
    /**
     * 评分：1-5星
     */
    private Integer rating;
    
    /**
     * 评分时间
     */
    @JsonFormat(locale="zh", timezone="GMT+8", pattern="yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat
    private Date ratingTime;
    
    /**
     * 评分内容
     */
    private String comment;
    
    private String delFlag;
}
