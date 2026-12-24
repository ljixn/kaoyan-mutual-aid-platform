package com.qing.entity;

import com.baomidou.mybatisplus.annotations.TableId;
import com.baomidou.mybatisplus.annotations.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;
import org.apache.commons.beanutils.BeanUtils;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.lang.reflect.InvocationTargetException;
import java.util.Date;

/**
 * 考研资讯
 * @Author QingShuai
 * @Date 2023 04 28
 **/
@Data
@TableName("information")
public class InformationEntity implements Serializable {

    public InformationEntity() {

    }

    public InformationEntity(Object obj) {
        try {
            BeanUtils.copyProperties(this, obj);
        } catch (IllegalAccessException | InvocationTargetException e) {
            // TODO Auto-generated catch block
            e.printStackTrace();
        }
    }

    /**
     * 主键id
     */
    @TableId
    private Long id;
    /**
     * 资讯标题
     */

    private String title;

    /**
     * 类型
     */

    private String categoryName;

    /**
     * 图片
     */

    private String picture;

    /**
     * 内容
     */

    private String content;

    /**
     * 点击次数
     */

    private Integer clickNum;


    @JsonFormat(locale="zh", timezone="GMT+8", pattern="yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat
    private Date createdTime;

    private Long createdBy;
    private String ownerRole;

    private Long updatedBy;

    @JsonFormat(locale="zh", timezone="GMT+8", pattern="yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat
    private Date updatedTime;


    /**
     * 发布日期
     */

    @JsonFormat(locale="zh", timezone="GMT+8", pattern="yyyy-MM-dd")
    @DateTimeFormat
    private Date publishTime;

    private String status;

    /**
     * 删除标志
     */
    private String delFlag;
}
