package com.qing.controller;

import com.qing.common.IgnoreAuth;
import com.qing.common.R;
import com.qing.entity.UserRatingEntity;
import com.qing.service.UserRatingService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.qing.dto.ResourceRequest;
import com.qing.security.*;
import javax.validation.Valid;

import javax.servlet.http.HttpServletRequest;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户评分
 */
@RestController
@RequestMapping("/userRating")
public class UserRatingController {

    @Autowired
    private UserRatingService userRatingService;

    @Autowired
    private HtmlSanitizer htmlSanitizer;

    @RequestMapping("/save")
    public R save(@Valid @RequestBody ResourceRequest.Rating requestBody, HttpServletRequest request) {
        Long userId = CurrentUser.id(request);
        UserRatingEntity ratingEntity = new UserRatingEntity();
        ratingEntity.setResourceId(requestBody.getResourceId());
        ratingEntity.setResourceType(requestBody.getResourceType());
        ratingEntity.setRating(requestBody.getRating());
        ratingEntity.setComment(htmlSanitizer.plainText(requestBody.getComment()));
        ratingEntity.setUserId(userId);
        ratingEntity.setDelFlag("1");
        userRatingService.submitRating(ratingEntity);
        return R.ok();
    }

    @RequestMapping("/my")
    public R myRating(@RequestParam Long resourceId,
                      @RequestParam String resourceType,
                      HttpServletRequest request) {
        Long userId = CurrentUser.id(request);
        if (resourceId == null || StringUtils.isBlank(resourceType)) {
            return R.error("参数不完整");
        }

        return R.ok().put("data", userRatingService.getUserResourceRating(userId, resourceId, resourceType));
    }

    @IgnoreAuth
    @RequestMapping("/summary")
    public R summary(@RequestParam Long resourceId, @RequestParam String resourceType) {
        if (resourceId == null || StringUtils.isBlank(resourceType)) {
            return R.error("参数不完整");
        }

        List<UserRatingEntity> ratingList = userRatingService.getResourceRatings(resourceId, resourceType);
        double totalScore = 0D;
        int ratingCount = 0;
        for (UserRatingEntity ratingEntity : ratingList) {
            if (ratingEntity == null || ratingEntity.getRating() == null) {
                continue;
            }
            totalScore += ratingEntity.getRating();
            ratingCount++;
        }

        double averageRating = ratingCount == 0 ? 0D : Math.round((totalScore / ratingCount) * 100D) / 100D;
        Map<String, Object> data = new HashMap<>();
        data.put("averageRating", averageRating);
        data.put("ratingCount", ratingCount);
        return R.ok().put("data", data);
    }
}
