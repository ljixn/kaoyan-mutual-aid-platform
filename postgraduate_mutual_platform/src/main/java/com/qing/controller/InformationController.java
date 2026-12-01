package com.qing.controller;

import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.qing.common.IgnoreAuth;
import com.qing.common.R;
import com.qing.common.ResponseResult;
import com.qing.entity.InformationEntity;
import com.qing.service.InformationService;
import com.qing.utils.MPUtil;
import com.qing.utils.PageUtils;
import com.qing.dto.ContentRequest;
import com.qing.dto.ResourceRequest;
import com.qing.security.*;
import javax.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.Date;
import java.util.Map;

/**
 * @Author QingShuai
 * @Date 2023 04 28
 **/
@RestController
@RequestMapping("/information")
@Slf4j
public class InformationController {

    @Autowired
    private InformationService informationService;

    @Autowired
    private OwnershipService ownershipService;

    @Autowired
    private HtmlSanitizer htmlSanitizer;

    /**
     * 前台列表
     * @param params
     * @param informationEntity
     * @return
     */
    @IgnoreAuth
    @RequestMapping("/list")
    public R list(@RequestParam Map<String, Object> params, InformationEntity informationEntity){
        params = RequestQuery.sanitize(params, "title", "categoryName", "status");
        EntityWrapper<InformationEntity> ew = new EntityWrapper<>();
        PageUtils page = informationService.queryPage(params, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, informationEntity), params), params));
        return R.ok().put("data",page);
    }


    /**
     * 最新资讯
     * @return
     */
    @IgnoreAuth
    @GetMapping("/latestArticleList")
    public ResponseResult latestArticleList(){
        ResponseResult result =  informationService.latestArticleList();
        return result;
    }

    /**
     * 热门文章
     * @return
     */
    @IgnoreAuth
    @GetMapping("/hotArticleList")
    public ResponseResult hotArticleList(){
        ResponseResult result =  informationService.hotArticleList();
        return result;
    }

    /**
     * 前端详情
     * @param id
     * @return
     */
    @IgnoreAuth
    @RequestMapping("/detail/{id}")
    public R detail(@PathVariable("id") String id){
        InformationEntity Information = informationService.selectById(id);
        if (Information == null) {
            throw new ApiException(404, "资讯不存在");
        }
        Information.setContent(htmlSanitizer.richText(Information.getContent()));
        Information.setClickNum(Information.getClickNum()+1);
        informationService.updateById(Information);
        return R.ok().put("data", Information);
    }

    /**
     * 后端列表
     */
    @RequestMapping("/page")
    public R page(@RequestParam Map<String, Object> params,InformationEntity information, HttpServletRequest request){
        ownershipService.requireAdmin(request);
        params = RequestQuery.sanitize(params, "title", "categoryName", "status");
        EntityWrapper<InformationEntity> ew = new EntityWrapper<InformationEntity>();
        PageUtils page = informationService.queryPage(params, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, information), params), params));
        return R.ok().put("data", page);
    }

    /**
     * 后端详情
     */
    @RequestMapping("/info/{id}")
    public R info(@PathVariable("id") String id) {
        InformationEntity information = informationService.selectById(id);
        information.setClickNum(information.getClickNum() + 1);
        informationService.updateById(information);
        return R.ok().put("data", information);

    }

    /**
     * 后端保存
     */
    @RequestMapping("/save")
    public R save(@Valid @RequestBody ContentRequest.Information requestBody, HttpServletRequest request){
        ownershipService.requireAdmin(request);
        InformationEntity information = new InformationEntity();
        information.setTitle(htmlSanitizer.plainText(requestBody.getTitle()));
        information.setCategoryName(requestBody.getCategoryName());
        information.setPicture(requestBody.getPicture());
        information.setContent(htmlSanitizer.richText(requestBody.getContent()));
        information.setClickNum(0);
        information.setId(new Date().getTime()+new Double(Math.floor(Math.random()*1000)).longValue());
        information.setCreatedTime(new Date());
        information.setCreatedBy(CurrentUser.id(request));
        information.setStatus("正常");
        informationService.insert(information);
        return R.ok();
    }


    /**
     * 修改
     */
    @RequestMapping("/update")
    public R update(@Valid @RequestBody ContentRequest.Information requestBody, HttpServletRequest request){
        ownershipService.requireAdmin(request);
        ownershipService.requireOwned("information", requestBody.getId(), request);
        InformationEntity information = informationService.selectById(requestBody.getId());
        if (information == null) throw new ApiException(404, "资讯不存在");
        information.setTitle(htmlSanitizer.plainText(requestBody.getTitle()));
        information.setCategoryName(requestBody.getCategoryName());
        information.setPicture(requestBody.getPicture());
        information.setContent(htmlSanitizer.richText(requestBody.getContent()));
        information.setUpdatedTime(new Date());
        informationService.updateById(information);//全部更新
        return R.ok();
    }


    /**
     * 删除
     */
    @RequestMapping("/delete")
    public R delete(@Valid @RequestBody ResourceRequest.Ids request, HttpServletRequest servletRequest){
        ownershipService.requireAdmin(servletRequest);
        informationService.deleteBatchIds(request.getIds());
        return R.ok();
    }
}
