package com.qing.controller;

import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.qing.common.R;
import com.qing.common.ResponseResult;
import com.qing.entity.ExperienceEntity;
import com.qing.service.ExperienceService;
import com.qing.utils.MPUtil;
import com.qing.utils.PageUtils;
import com.qing.dto.ContentRequest;
import com.qing.dto.ResourceRequest;
import com.qing.security.*;
import com.qing.service.ContentCommandService;
import javax.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.Date;
import java.util.Map;

/**
 * @Author QingShuai
 * @Date 2023 04 30
 **/
@RestController
@RequestMapping("/experience")
public class ExperienceController {

    @Autowired
    private ExperienceService experienceService;

    @Autowired
    private HtmlSanitizer htmlSanitizer;

    @Autowired
    private ContentCommandService contentCommandService;

    /**
     * 前台列表
     * @param params
     * @param experienceEntity
     * @param request
     * @return
     */
    @RequestMapping("/my")
    public R list(@RequestParam Map<String, Object> params, ExperienceEntity experienceEntity, HttpServletRequest request){
        params = RequestQuery.sanitize(params, "title", "categoryName", "status", "createdTime");
        if(!CurrentUser.isAdmin(request)){
            experienceEntity.setCreatedBy(CurrentUser.id(request));
            experienceEntity.setOwnerRole(CurrentUser.role(request));
        }
        EntityWrapper<ExperienceEntity> ew = new EntityWrapper<>();
        PageUtils page = experienceService.queryPage(params, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, experienceEntity), params), params));
        return R.ok().put("data",page);
    }

    /**
     * 最热文章
     * @return
     */
    @RequestMapping("/list")
    public R publicList(@RequestParam Map<String, Object> params, ExperienceEntity experienceEntity){
        params = RequestQuery.sanitize(params, "title", "categoryName", "createdTime");
        experienceEntity.setStatus("通过");
        PageUtils page = experienceService.queryPage(params, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(new EntityWrapper<ExperienceEntity>(), experienceEntity), params), params));
        if (page.getList() != null) {
            for (Object item : page.getList()) {
                ExperienceEntity experience = (ExperienceEntity) item;
                experience.setContent(htmlSanitizer.richText(experience.getContent()));
            }
        }
        return R.ok().put("data", page);
    }

    @GetMapping("/hotArticleList")
    public ResponseResult hotArticleList(){
        ResponseResult result =  experienceService.hotArticleList();
        return result;
    }

    /**
     * 最新文章
     * @return
     */
    @GetMapping("/latestArticleList")
    public ResponseResult latestArticleList(){
        ResponseResult result =  experienceService.latestArticleList();
        return result;
    }

    /**
     * 前端详情
     * @param id
     * @return
     */
    @RequestMapping("/detail/{id}")
    public R detail(@PathVariable("id") String id, HttpServletRequest request){
        ExperienceEntity experience = experienceService.selectById(id);
        requireVisible(experience, request);
        experience.setContent(htmlSanitizer.richText(experience.getContent()));
        experience.setClickNum(experience.getClickNum()+1);
        experienceService.updateById(experience);
        return R.ok().put("data", experience);
    }

    /**
     * 后端列表
     */
    @RequestMapping("/page")
    public R page(@RequestParam Map<String, Object> params,ExperienceEntity experience, HttpServletRequest request){
        params = RequestQuery.sanitize(params, "title", "categoryName", "status", "createdTime");
        if(!CurrentUser.isAdmin(request)){
            experience.setCreatedBy(CurrentUser.id(request));
            experience.setOwnerRole(CurrentUser.role(request));
        }
        EntityWrapper<ExperienceEntity> ew = new EntityWrapper<ExperienceEntity>();
        PageUtils page = experienceService.queryPage(params, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, experience), params), params));

        return R.ok().put("data", page);
    }

    /**
     * 后端详情
     */
    @RequestMapping("/info/{id}")
    public R info(@PathVariable("id") String id, HttpServletRequest request){
        return detail(id, request);
    }

    /**
     * 后端保存
     */
    @RequestMapping("/save")
    public R save(@Valid @RequestBody ContentRequest.Article requestBody, HttpServletRequest request){
        contentCommandService.createExperience(requestBody, request);
        return R.ok();
    }

    /**
     * 修改
     */
    @RequestMapping("/update")
    public R update(@Valid @RequestBody ContentRequest.Article requestBody, HttpServletRequest request){
        contentCommandService.updateExperience(requestBody, request);
        return R.ok();
    }

    /**
     * 删除
     */
    @RequestMapping("/delete")
    public R delete(@Valid @RequestBody ResourceRequest.Ids requestBody, HttpServletRequest request){
        contentCommandService.requireExperienceOwners(requestBody.getIds(), request);
        experienceService.deleteBatchIds(requestBody.getIds());
        return R.ok();
    }

    private void requireVisible(ExperienceEntity experience, HttpServletRequest request) {
        if (experience == null) throw new ApiException(404, "经验分享不存在");
        if ("通过".equals(experience.getStatus())) return;
        if (request.getAttribute(CurrentUser.USER_ID) == null
                || (!CurrentUser.isAdmin(request) && (!CurrentUser.id(request).equals(experience.getCreatedBy())
                    || !CurrentUser.role(request).equals(experience.getOwnerRole())))) {
            throw new ApiException(404, "经验分享不存在");
        }
    }

}
