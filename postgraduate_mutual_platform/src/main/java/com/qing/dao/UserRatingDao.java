package com.qing.dao;

import com.baomidou.mybatisplus.mapper.BaseMapper;
import com.qing.entity.UserRatingEntity;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 用户评分DAO
 */
public interface UserRatingDao extends BaseMapper<UserRatingEntity> {
    
    /**
     * 获取用户的所有评分
     */
    List<UserRatingEntity> getUserRatings(@Param("userId") Long userId);
    
    /**
     * 获取资源的所有评分
     */
    List<UserRatingEntity> getResourceRatings(@Param("resourceId") Long resourceId, @Param("resourceType") String resourceType);
    
    /**
     * 获取用户对特定资源的评分
     */
    UserRatingEntity getUserResourceRating(@Param("userId") Long userId, @Param("resourceId") Long resourceId, @Param("resourceType") String resourceType);
}
