package com.qing.controller;

import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.qing.common.IgnoreAuth;
import com.qing.common.R;
import com.qing.entity.DiscussMaterialEntity;
import com.qing.service.DiscussCommodityService;
import com.qing.service.DiscussExperienceService;
import com.qing.service.DiscussInformationService;
import com.qing.service.DiscussMaterialService;
import com.qing.utils.MPUtil;
import com.qing.utils.PageUtils;
import com.qing.dto.ResourceRequest;
import com.qing.security.*;
import com.qing.service.MaterialService;
import javax.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.util.Date;
import java.util.Map;

@RestController
@RequestMapping("/discussmaterial")
public class DiscussMaterialController {
    @Autowired
    private DiscussMaterialService discussMaterialService;

    @Autowired
    private MaterialService materialService;

    @Autowired
    private HtmlSanitizer htmlSanitizer;

    /**
     * 前端列表
     */
    @IgnoreAuth
    @RequestMapping("/list")
    public R list(@RequestParam Map<String, Object> params, DiscussMaterialEntity discussMaterialEntity, HttpServletRequest request){
        EntityWrapper<DiscussMaterialEntity> ew = new EntityWrapper<DiscussMaterialEntity>();
        PageUtils page = discussMaterialService.queryPage(params, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, discussMaterialEntity), params), params));
        return R.ok().put("data", page);
    }

    /**
     * 后端保存
     */
    @RequestMapping("/save")
    public R save(@Valid @RequestBody ResourceRequest.Comment requestBody, HttpServletRequest request){
        Long userId = CurrentUser.id(request);
        if (materialService.selectById(requestBody.getRefid()) == null) throw new ApiException(404, "资料不存在");
        DiscussMaterialEntity discussMaterialEntity = new DiscussMaterialEntity();
        discussMaterialEntity.setRefid(requestBody.getRefid());
        discussMaterialEntity.setContent(htmlSanitizer.plainText(requestBody.getContent()));
        discussMaterialEntity.setId(new Date().getTime()+new Double(Math.floor(Math.random()*1000)).longValue());
        discussMaterialEntity.setUserId(userId);
        discussMaterialEntity.setAddTime(new Date());
        discussMaterialService.insert(discussMaterialEntity);

        return R.ok();
    }

}
