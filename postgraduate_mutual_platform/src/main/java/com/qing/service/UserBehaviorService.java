package com.qing.service;

import com.baomidou.mybatisplus.service.IService;
import com.qing.entity.UserBehaviorEntity;

import java.util.List;
import java.util.Map;

/**
 * 用户行为服务
 */
public interface UserBehaviorService extends IService<UserBehaviorEntity> {
    
    /**
     * 记录用户行为
     */
    void recordBehavior(UserBehaviorEntity behavior);
    
    /**
     * 获取用户对特定资源的行为
     */
    List<UserBehaviorEntity> getUserResourceBehavior(Map<String, Object> params);
    
    /**
     * 获取用户的所有行为
     */
    List<UserBehaviorEntity> getUserBehaviors(Long userId);
    
    /**
     * 获取资源的所有行为
     */
    List<UserBehaviorEntity> getResourceBehaviors(Long resourceId, String resourceType);
}
