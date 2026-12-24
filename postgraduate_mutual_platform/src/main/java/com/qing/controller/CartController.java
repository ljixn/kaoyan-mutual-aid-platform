package com.qing.controller;

import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.baomidou.mybatisplus.mapper.Wrapper;

import com.qing.common.R;
import com.qing.entity.CartEntity;
import com.qing.entity.view.CartView;
import com.qing.service.CartService;
import com.qing.utils.MPUtil;
import com.qing.utils.PageUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Date;
import java.util.Map;
import com.qing.dto.ResourceRequest;
import com.qing.security.*;
import com.qing.service.ProductOrderService;
import javax.validation.Valid;


@RestController
@RequestMapping("/cart")
public class CartController {
    @Autowired
    private CartService cartService;

    @Autowired
    private OwnershipService ownershipService;

    @Autowired
    private ProductOrderService productOrderService;

    /**
     * 前端列表
     */
    @RequestMapping("/list")
    public R list(@RequestParam Map<String, Object> params,CartEntity cart, HttpServletRequest request){
        Map<String, Object> safeParams = RequestQuery.sanitize(params, "goodName", "tableName");
        if (!CurrentUser.isAdmin(request)) {
            cart.setUserId(CurrentUser.id(request));
            cart.setUserRole(CurrentUser.role(request));
        }
        EntityWrapper<CartEntity> ew = new EntityWrapper<CartEntity>();
		PageUtils page = cartService.queryPage(safeParams, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, cart), safeParams), safeParams));
        return R.ok().put("data", page);
    }


    /**
     * 前端详情
     */
    @RequestMapping("/detail/{id}")
    public R detail(@PathVariable("id") Long id, HttpServletRequest request){
        CartEntity cart = cart(id, request);
        return R.ok().put("data", cart);
    }
    

    /**
     * 后端保存
     */
    @RequestMapping("/save")
    public R save(@Valid @RequestBody ResourceRequest.Cart requestBody, HttpServletRequest request){
        ProductOrderService.Product product = productOrderService.requireProduct(requestBody.getTableName(), requestBody.getGoodId());
        CartEntity cart = new CartEntity();
        cart.setId(new Date().getTime()+new Double(Math.floor(Math.random()*1000)).longValue());
        cart.setUserId(CurrentUser.id(request));
        cart.setUserRole(CurrentUser.role(request));
        cart.setTableName(requestBody.getTableName());
        cart.setGoodId(requestBody.getGoodId());
        cart.setGoodName(product.getName());
        cart.setPrice(product.getPrice());
        cart.setPicture(product.getPicture());
        cart.setQuantity(requestBody.getQuantity());
        cart.setAddTime(new Date());
        cart.setCreatedTime(new Date());
        cart.setDelFlag("1");
        cartService.insert(cart);
        return R.ok();
    }


    /**
     * 修改
     */
    @RequestMapping("/update")
    public R update(@Valid @RequestBody ResourceRequest.Cart requestBody, HttpServletRequest request){
        CartEntity cart = cart(requestBody.getId(), request);
        cart.setQuantity(requestBody.getQuantity());
        cartService.updateById(cart);
        return R.ok();
    }
    

    /**
     * 删除
     */
    @RequestMapping("/delete")
    public R delete(@Valid @RequestBody ResourceRequest.Ids requestBody, HttpServletRequest request){
        ownershipService.requireOwned("cart", requestBody.getIds(), request);
        cartService.deleteBatchIds(requestBody.getIds());
        return R.ok();
    }

    private CartEntity cart(Long id, HttpServletRequest request) {
        ownershipService.requireOwned("cart", id, request);
        CartEntity cart = cartService.selectById(id);
        if (cart == null) throw new ApiException(404, "购物车记录不存在");
        return cart;
    }

}
