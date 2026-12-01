package com.qing.controller;

import com.qing.common.R;
import com.qing.entity.UserBehaviorEntity;
import com.qing.service.UserBehaviorService;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import com.qing.dto.ResourceRequest;
import com.qing.security.CurrentUser;
import com.qing.security.HtmlSanitizer;
import javax.validation.Valid;

import javax.servlet.http.HttpServletRequest;

/**
 * 用户行为记录
 */
@RestController
@RequestMapping("/userBehavior")
public class UserBehaviorController {

    @Autowired
    private UserBehaviorService userBehaviorService;

    @Autowired
    private HtmlSanitizer htmlSanitizer;

    @RequestMapping("/save")
    public R save(@Valid @RequestBody ResourceRequest.Behavior requestBody, HttpServletRequest request) {
        Long userId = CurrentUser.id(request);
        UserBehaviorEntity behaviorEntity = new UserBehaviorEntity();
        behaviorEntity.setResourceId(requestBody.getResourceId());
        behaviorEntity.setResourceType(requestBody.getResourceType());
        behaviorEntity.setBehaviorType(requestBody.getBehaviorType());
        behaviorEntity.setDuration(requestBody.getDuration());
        behaviorEntity.setUserId(userId);
        behaviorEntity.setDelFlag("1");
        userBehaviorService.recordBehavior(behaviorEntity);
        return R.ok();
    }
}
