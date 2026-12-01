package com.qing.service;

import com.baomidou.mybatisplus.service.IService;
import com.qing.entity.UserRatingEntity;

import java.util.List;

/**
 * 用户评分服务
 */
public interface UserRatingService extends IService<UserRatingEntity> {
    
    /**
     * 提交用户评分
     */
    void submitRating(UserRatingEntity rating);
    
    /**
     * 获取用户的所有评分
     */
    List<UserRatingEntity> getUserRatings(Long userId);
    
    /**
     * 获取资源的所有评分
     */
    List<UserRatingEntity> getResourceRatings(Long resourceId, String resourceType);
    
    /**
     * 获取用户对特定资源的评分
     */
    UserRatingEntity getUserResourceRating(Long userId, Long resourceId, String resourceType);
}
