package com.qing.controller;

import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.qing.common.R;
import com.qing.entity.CommodityEntity;
import com.qing.dto.ContentRequest;
import com.qing.dto.ResourceRequest;
import com.qing.security.*;
import com.qing.service.ContentCommandService;
import javax.validation.Valid;
import com.qing.service.CommodityService;
import com.qing.utils.PictureResolver;
import com.qing.utils.MPUtil;
import com.qing.utils.PageUtils;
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
@RequestMapping("/commodity")
public class CommodityController {

    @Autowired
    private CommodityService commodityService;

    @Autowired
    private ContentCommandService contentCommandService;

    @Autowired
    private OwnershipService ownershipService;

    @Autowired
    private HtmlSanitizer htmlSanitizer;

    /**
     * 前端列表
     */
    @RequestMapping("/list")
    public R list(@RequestParam Map<String, Object> params, CommodityEntity commodityEntity){
        params = RequestQuery.sanitize(params, "name", "categoryName", "status", "createdTime");
        commodityEntity.setStatus("通过");
        EntityWrapper<CommodityEntity> ew = new EntityWrapper<CommodityEntity>();
        PageUtils page = commodityService.queryPage(params, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, commodityEntity), params), params));
        if (page.getList() != null) {
            for (Object item : page.getList()) {
                if (item instanceof CommodityEntity) {
                    CommodityEntity commodity = (CommodityEntity) item;
                    commodity.setPicture(PictureResolver.resolveCommodityPicture(commodity.getName(), commodity.getPicture()));
                    commodity.setIntroduction(htmlSanitizer.richText(commodity.getIntroduction()));
                }
            }
        }
        return R.ok().put("data", page);
    }

    /**
     * 前端详情
     */
    @RequestMapping("/detail/{id}")
    public R detail(@PathVariable("id") String id, HttpServletRequest request){
        CommodityEntity commodityEntity = commodityService.selectById(id);
        requireVisible(commodityEntity, request);
        commodityEntity.setPicture(PictureResolver.resolveCommodityPicture(commodityEntity.getName(), commodityEntity.getPicture()));
        commodityEntity.setIntroduction(htmlSanitizer.richText(commodityEntity.getIntroduction()));
        return R.ok().put("data", commodityEntity);
    }


    /**
     * 后端详情
     * @param id
     * @return
     */
    @RequestMapping("/info/{id}")
    public R info(@PathVariable("id") String id, HttpServletRequest request){
        return detail(id, request);
    }

    /**
     * 修改
     * @param commodityEntity
     * @param request
     * @return
     */
    @RequestMapping("/update")
    public R update(@Valid @RequestBody ContentRequest.Commodity requestBody, HttpServletRequest request){
        contentCommandService.updateCommodity(requestBody, request);
        return R.ok();
    }

    /**
     * 根据id修改商品状态为已下架
     * @param id
     * @return
     */
    @RequestMapping("/update/{id}")
    public R updateById(@PathVariable("id") Long id, HttpServletRequest request){
        contentCommandService.changeCommodityStatus(id, "已下架", request);
        return R.ok();
    }

    /**
     * 后端列表
     */
    @RequestMapping("/page")
    public R page(@RequestParam Map<String, Object> params,CommodityEntity commodity, HttpServletRequest request){
        params = RequestQuery.sanitize(params, "name", "categoryName", "status", "createdTime");
        if(!CurrentUser.isAdmin(request)){
            commodity.setCreatedBy(CurrentUser.id(request));
            commodity.setOwnerRole(CurrentUser.role(request));
        }
        EntityWrapper<CommodityEntity> ew = new EntityWrapper<CommodityEntity>();
        PageUtils page = commodityService.queryPage(params, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, commodity), params), params));
        if (page.getList() != null) {
            for (Object item : page.getList()) {
                if (item instanceof CommodityEntity) {
                    CommodityEntity product = (CommodityEntity) item;
                    product.setPicture(PictureResolver.resolveCommodityPicture(product.getName(), product.getPicture()));
                    product.setIntroduction(htmlSanitizer.richText(product.getIntroduction()));
                }
            }
        }
        return R.ok().put("data", page);
    }


    /**
     * 后端保存
     */
    @RequestMapping("/save")
    public R save(@Valid @RequestBody ContentRequest.Commodity requestBody, HttpServletRequest request){
        contentCommandService.createCommodity(requestBody, request);
        return R.ok();
    }

    /**
     * 删除
     */
    @RequestMapping("/delete")
    public R delete(@Valid @RequestBody ResourceRequest.Ids requestBody, HttpServletRequest request){
        for (Long id : requestBody.getIds()) {
            ownershipService.requireOwned("commodity", id, request);
        }
        commodityService.deleteBatchIds(requestBody.getIds());
        return R.ok();
    }

    private void requireVisible(CommodityEntity commodity, HttpServletRequest request) {
        if (commodity == null) throw new ApiException(404, "商品不存在");
        if ("通过".equals(commodity.getStatus())) return;
        if (request.getAttribute(CurrentUser.USER_ID) == null
                || (!CurrentUser.isAdmin(request) && (!CurrentUser.id(request).equals(commodity.getCreatedBy())
                    || !CurrentUser.role(request).equals(commodity.getOwnerRole())))) {
            throw new ApiException(404, "商品不存在");
        }
    }
}
