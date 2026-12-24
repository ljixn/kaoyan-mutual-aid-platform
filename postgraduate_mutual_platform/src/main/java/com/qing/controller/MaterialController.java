package com.qing.controller;

import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.qing.common.R;
import com.qing.entity.MaterialEntity;
import com.qing.entity.UserBehaviorEntity;
import com.qing.service.MaterialService;
import com.qing.service.UserBehaviorService;
import com.qing.utils.PictureResolver;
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
@RequestMapping("/material")
public class MaterialController {

    @Autowired
    private MaterialService materialService;

    @Autowired
    private UserBehaviorService userBehaviorService;

    @Autowired
    private ContentCommandService contentCommandService;

    @Autowired
    private HtmlSanitizer htmlSanitizer;

    /**
     * 前端列表
     */
    @RequestMapping("/my")
    public R list(@RequestParam Map<String, Object> params, MaterialEntity materialEntity, HttpServletRequest request){
        params = RequestQuery.sanitize(params, "title", "categoryName", "status", "createdTime");
        if(!CurrentUser.isAdmin(request)){
            materialEntity.setCreatedBy(CurrentUser.id(request));
            materialEntity.setOwnerRole(CurrentUser.role(request));
        }
        EntityWrapper<MaterialEntity> ew = new EntityWrapper<MaterialEntity>();
        PageUtils page = materialService.queryPage(params, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, materialEntity), params), params));
        if (page.getList() != null) {
            for (Object item : page.getList()) {
                if (item instanceof MaterialEntity) {
                    MaterialEntity material = (MaterialEntity) item;
                    material.setPicture(PictureResolver.resolveMaterialPicture(material.getTitle(), material.getCategoryName(), material.getPicture()));
                }
            }
        }
        return R.ok().put("data", page);
    }

    @RequestMapping("/list")
    public R publicList(@RequestParam Map<String, Object> params, MaterialEntity materialEntity){
        params = RequestQuery.sanitize(params, "title", "categoryName", "createdTime");
        materialEntity.setStatus("通过");
        PageUtils page = materialService.queryPage(params, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(new EntityWrapper<MaterialEntity>(), materialEntity), params), params));
        sanitizePage(page);
        return R.ok().put("data", page);
    }

    /**
     * 前端详情
     */
    @RequestMapping("/detail/{id}")
    public R detail(@PathVariable("id") String id, HttpServletRequest request){
        MaterialEntity materialEntity = materialService.selectById(id);
        requireVisible(materialEntity, request);
        if (materialEntity != null) {
            materialEntity.setPicture(PictureResolver.resolveMaterialPicture(materialEntity.getTitle(), materialEntity.getCategoryName(), materialEntity.getPicture()));
            materialEntity.setIntroduction(htmlSanitizer.richText(materialEntity.getIntroduction()));
            materialEntity.setContent(htmlSanitizer.richText(materialEntity.getContent()));
        }
        recordViewBehavior(materialEntity, request);
        return R.ok().put("data", materialEntity);
    }

    /**
     * 详情
     * @param id
     * @return
     */
    @RequestMapping("/info/{id}")
    public R info(@PathVariable("id") String id, HttpServletRequest request){
        return detail(id, request);
    }

    @RequestMapping("/update")
    public R update(@Valid @RequestBody ContentRequest.Material requestBody, HttpServletRequest request){
        contentCommandService.updateMaterial(requestBody, request);
        return R.ok();
    }

    /**
     * 修改：根据id
     * @param id
     * @return
     */
    @RequestMapping("/update/{id}")
    public R updateById(@PathVariable("id") Long id, HttpServletRequest request){
        contentCommandService.changeMaterialStatus(id, "已下架", request);
        return R.ok();
    }

    /**
     * 后端列表
     */
    @RequestMapping("/page")
    public R page(@RequestParam Map<String, Object> params,MaterialEntity material, HttpServletRequest request){
        params = RequestQuery.sanitize(params, "title", "categoryName", "status", "createdTime");
        if(!CurrentUser.isAdmin(request)){
            material.setCreatedBy(CurrentUser.id(request));
            material.setOwnerRole(CurrentUser.role(request));
        }
        EntityWrapper<MaterialEntity> ew = new EntityWrapper<MaterialEntity>();
        PageUtils page = materialService.queryPage(params, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, material), params), params));
        sanitizePage(page);
        return R.ok().put("data", page);
    }


    /**
     * 后端保存
     */
    @RequestMapping("/save")
    public R save(@Valid @RequestBody ContentRequest.Material requestBody, HttpServletRequest request){
        contentCommandService.createMaterial(requestBody, request);
        return R.ok();
    }

    /**
     * 删除
     */
    @RequestMapping("/delete")
    public R delete(@Valid @RequestBody ResourceRequest.Ids requestBody, HttpServletRequest request){
        for (Long id : requestBody.getIds()) {
            contentCommandService.requireMaterialOwner(id, request);
        }
        materialService.deleteBatchIds(requestBody.getIds());
        return R.ok();
    }

    private void recordViewBehavior(MaterialEntity materialEntity, HttpServletRequest request) {
        if (materialEntity == null) {
            return;
        }
        Long userId = request.getAttribute(CurrentUser.USER_ID) == null ? null : CurrentUser.id(request);
        UserBehaviorEntity behaviorEntity = new UserBehaviorEntity();
        behaviorEntity.setUserId(userId);
        behaviorEntity.setResourceId(materialEntity.getId());
        behaviorEntity.setResourceType("material");
        behaviorEntity.setBehaviorType("view");
        behaviorEntity.setDelFlag("1");
        userBehaviorService.recordBehavior(behaviorEntity);
    }

    private void requireVisible(MaterialEntity material, HttpServletRequest request) {
        if (material == null) throw new ApiException(404, "资料不存在");
        if ("通过".equals(material.getStatus())) return;
        if (request.getAttribute(CurrentUser.USER_ID) == null
                || (!CurrentUser.isAdmin(request) && (!CurrentUser.id(request).equals(material.getCreatedBy())
                    || !CurrentUser.role(request).equals(material.getOwnerRole())))) {
            throw new ApiException(404, "资料不存在");
        }
    }

    private void sanitizePage(PageUtils page) {
        if (page.getList() == null) return;
        for (Object item : page.getList()) {
            MaterialEntity material = (MaterialEntity) item;
            material.setPicture(PictureResolver.resolveMaterialPicture(material.getTitle(), material.getCategoryName(), material.getPicture()));
            material.setIntroduction(htmlSanitizer.richText(material.getIntroduction()));
            material.setContent(htmlSanitizer.richText(material.getContent()));
        }
    }

}
