package com.qing.controller;

import com.qing.common.R;
import com.qing.service.RecommendationService;
import com.qing.config.RecommendationProperties;
import com.qing.security.CurrentUser;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.*;

/**
 * 推荐控制器
 */
@RestController
@RequestMapping("/recommendation")
public class RecommendationController {

    @Autowired
    private RecommendationService recommendationService;

    @Autowired
    private RecommendationProperties recommendationProperties;

    /**
     * 为当前用户生成推荐
     */
    @RequestMapping("/generate")
    public R generateRecommendations(HttpServletRequest request) {
        Long userId = CurrentUser.id(request);

        recommendationService.generateRecommendations(userId);
        return R.ok("推荐生成成功");
    }

    /**
     * 获取当前用户推荐列表
     */
    @RequestMapping("/list")
    public R getRecommendations(HttpServletRequest request, @RequestParam(defaultValue = "10") Integer limit) {
        Long userId = CurrentUser.id(request);

        return R.ok().put("data", recommendationService.getUserRecommendations(userId, limit));
    }

    /**
     * 获取资料推荐详情列表（前端直接展示使用）
     */
    @RequestMapping("/materialList")
    public R getMaterialRecommendationList(HttpServletRequest request,
                                           @RequestParam(defaultValue = "10") Integer limit,
                                           @RequestParam(defaultValue = "false") Boolean refresh) {
        Long userId = CurrentUser.id(request);

        return R.ok().put("data", recommendationService.getMaterialRecommendations(userId, limit, Boolean.TRUE.equals(refresh)));
    }

    /**
     * 获取推荐系统配置
     */
    @RequestMapping("/getConfig")
    public R getConfig() {
        Map<String, Object> config = new LinkedHashMap<>();
        config.put("similarityMethod", "cosine");
        config.put("topK", recommendationProperties.getTopK());
        config.put("coldStartEnabled", recommendationProperties.isColdStartEnabled());
        config.put("minInteraction", recommendationProperties.getMinInteraction());
        config.put("halfLifeDays", recommendationProperties.getHalfLifeDays());
        config.put("evaluationK", recommendationProperties.getEvaluationK());
        return R.ok().put("data", config);
    }

    /**
     * 获取推荐系统统计数据
     */
    @RequestMapping("/statistics")
    public R getStatistics() {
        return R.ok().put("data", recommendationService.statistics());
    }

    /**
     * 获取推荐效果评估指标
     */
    @RequestMapping("/metrics")
    public R getMetrics() {
        return R.ok().put("data", recommendationService.offlineMetrics());
    }

    /**
     * 重新计算所有用户的推荐
     */
    @RequestMapping("/regenerateAll")
    public R regenerateAllRecommendations() {
        int userCount = recommendationService.regenerateAllRecommendations();
        return R.ok("推荐重新计算成功").put("data", Collections.singletonMap("userCount", userCount));
    }
}
