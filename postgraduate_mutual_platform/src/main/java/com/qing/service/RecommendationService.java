package com.qing.service;

import com.baomidou.mybatisplus.service.IService;
import com.qing.entity.RecommendationEntity;

import java.util.List;
import java.util.Map;

/**
 * 推荐服务
 */
public interface RecommendationService extends IService<RecommendationEntity> {
    
    /**
     * 为用户生成推荐
     */
    void generateRecommendations(Long userId);
    
    /**
     * 获取用户的推荐列表
     */
    List<RecommendationEntity> getUserRecommendations(Long userId, Integer limit);
    
    /**
     * 基于协同过滤获取推荐
     */
    List<RecommendationEntity> getCollaborativeRecommendations(Long userId, Integer limit);

    int regenerateAllRecommendations();

    Map<String, Object> statistics();

    Map<String, Object> offlineMetrics();

    List<Map<String, Object>> getMaterialRecommendations(Long userId, int limit, boolean refresh);
}
