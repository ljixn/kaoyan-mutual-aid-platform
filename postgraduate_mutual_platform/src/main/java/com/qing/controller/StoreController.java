package com.qing.controller;

import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.baomidou.mybatisplus.mapper.Wrapper;
import com.qing.common.R;
import com.qing.entity.StoreEntity;
import com.qing.entity.UserBehaviorEntity;
import com.qing.service.StoreService;
import com.qing.service.UserBehaviorService;
import com.qing.service.ProductOrderService;
import com.qing.utils.MPUtil;
import com.qing.utils.PageUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Date;
import java.util.Map;
import com.qing.dto.ResourceRequest;
import com.qing.security.*;
import javax.validation.Valid;


/**
 * 收藏表
 * 后端接口
 */
@RestController
@RequestMapping("/store")
public class StoreController {

    @Autowired
    private StoreService storeService;

    @Autowired
    private UserBehaviorService userBehaviorService;

    @Autowired
    private OwnershipService ownershipService;

    @Autowired
    private ProductOrderService productOrderService;

    /**
     * 后端列表
     * @param params
     * @param store
     * @param request
     * @return
     */
    @RequestMapping("/page")
    public R page(@RequestParam Map<String, Object> params,StoreEntity store, HttpServletRequest request){
        params = RequestQuery.sanitize(params, "title", "tableName");
        if (!CurrentUser.isAdmin(request)) {
            store.setCreatedBy(CurrentUser.id(request));
            store.setOwnerRole(CurrentUser.role(request));
        }
        EntityWrapper<StoreEntity> ew = new EntityWrapper<StoreEntity>();
        PageUtils page = storeService.queryPage(params, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, store), params), params));
        return R.ok().put("data", page);
    }
    
    /**
     * 前端列表
     */
    @RequestMapping("/list")
    public R list(@RequestParam Map<String, Object> params,StoreEntity store, HttpServletRequest request){
        params = RequestQuery.sanitize(params, "title", "tableName");
        if (!CurrentUser.isAdmin(request)) {
            store.setCreatedBy(CurrentUser.id(request));
            store.setOwnerRole(CurrentUser.role(request));
        }
        EntityWrapper<StoreEntity> ew = new EntityWrapper<StoreEntity>();
		PageUtils page = storeService.queryPage(params, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, store), params), params));
        return R.ok().put("data", page);
    }


    @RequestMapping("/info/{id}")
    public R info(@PathVariable("id") Long id, HttpServletRequest request){
        StoreEntity store = store(id, request);
        return R.ok().put("data", store);
    }


    /**
     * 前端详情
     */
    @RequestMapping("/detail/{id}")
    public R detail(@PathVariable("id") Long id, HttpServletRequest request){
        StoreEntity store = store(id, request);
        return R.ok().put("data", store);
    }

    

    /**
     * 删除
     */
    @RequestMapping("/delete")
    public R delete(@Valid @RequestBody ResourceRequest.Ids requestBody, HttpServletRequest request){
        ownershipService.requireOwned("store", requestBody.getIds(), request);
        storeService.deleteBatchIds(requestBody.getIds());
        return R.ok();
    }

    private StoreEntity store(Long id, HttpServletRequest request) {
        ownershipService.requireOwned("store", id, request);
        StoreEntity store = storeService.selectById(id);
        if (store == null) throw new ApiException(404, "收藏不存在");
        return store;
    }

    /**
     * 后端保存
     * @param store
     * @param request
     * @return
     */
    @RequestMapping("/save")
    public R save(@Valid @RequestBody ResourceRequest.Store requestBody, HttpServletRequest request){
        Long userId = CurrentUser.id(request);
        ProductOrderService.Product product = productOrderService.requireProduct(requestBody.getTableName(), requestBody.getRefid());
        StoreEntity store = new StoreEntity();
        store.setId(new Date().getTime()+new Double(Math.floor(Math.random()*1000)).longValue());
        store.setRefid(requestBody.getRefid());
        store.setTableName(requestBody.getTableName());
        store.setTitle(product.getName());
        store.setPicture(product.getPicture());
        store.setCreatedBy(userId);
        store.setOwnerRole(CurrentUser.role(request));
        store.setCreatedTime(new Date());
        store.setDelFlag("1");
        storeService.insert(store);
        if (store.getRefid() != null && store.getTableName() != null) {
            UserBehaviorEntity behaviorEntity = new UserBehaviorEntity();
            behaviorEntity.setUserId(userId);
            behaviorEntity.setResourceId(store.getRefid());
            behaviorEntity.setResourceType(store.getTableName());
            behaviorEntity.setBehaviorType("collect");
            behaviorEntity.setDelFlag("1");
            userBehaviorService.recordBehavior(behaviorEntity);
        }
        return R.ok();
    }
}
