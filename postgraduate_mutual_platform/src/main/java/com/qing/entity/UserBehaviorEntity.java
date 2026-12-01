package com.qing.entity;

import com.baomidou.mybatisplus.annotations.TableId;
import com.baomidou.mybatisplus.annotations.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.util.Date;

/**
 * 用户行为表
 */
@Data
@TableName("user_behavior")
public class UserBehaviorEntity implements Serializable {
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
     * 行为类型：view, download, collect, share
     */
    private String behaviorType;
    
    /**
     * 行为发生时间
     */
    @JsonFormat(locale="zh", timezone="GMT+8", pattern="yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat
    private Date behaviorTime;
    
    /**
     * 行为持续时间（秒）
     */
    private Integer duration;
    
    /**
     * 行为权重
     */
    private Double weight;
    
    private String delFlag;

    private String eventKey;
}
