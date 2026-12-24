package com.qing.controller;

import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.qing.common.R;
import com.qing.entity.OrdersEntity;
import com.qing.dto.ResourceRequest;
import com.qing.domain.OrderStatus;
import com.qing.security.*;
import com.qing.service.OrderCommandService;
import com.qing.service.OrdersService;
import com.qing.service.CommodityService;
import com.qing.service.MaterialService;
import com.qing.entity.CommodityEntity;
import com.qing.entity.MaterialEntity;
import com.qing.utils.MPUtil;
import com.qing.utils.PageUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.*;
import javax.validation.Valid;


@RestController
@RequestMapping("/orders")
public class OrdersController {
    @Autowired
    private OrdersService ordersService;

    @Autowired
    private OwnershipService ownershipService;

    @Autowired
    private CommodityService commodityService;

    @Autowired
    private MaterialService materialService;

    @Autowired
    private OrderCommandService orderCommandService;

    @Autowired
    private com.qing.dao.OrderCheckoutDao orderCheckoutDao;


    /**
     * 后端列表
     */
    @RequestMapping("/page")
    public R page(@RequestParam Map<String, Object> params, OrdersEntity order, HttpServletRequest request){

        params = RequestQuery.sanitize(params, "orderId", "status", "goodName");
        if (!CurrentUser.isAdmin(request)) {
            order.setUserId(CurrentUser.id(request));
            order.setUserRole(CurrentUser.role(request));
        }
        EntityWrapper<OrdersEntity> ew = new EntityWrapper<OrdersEntity>();
		PageUtils page = ordersService.queryPage(params, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, order), params), params));
        return R.ok().put("data", page);
    }
    
    /**
     * 前端列表
     */
    @RequestMapping("/list")
    public R list(@RequestParam Map<String, Object> params, OrdersEntity order, HttpServletRequest request){
        params = RequestQuery.sanitize(params, "orderId", "status", "goodName");
        if (!CurrentUser.isAdmin(request)) {
            order.setUserId(CurrentUser.id(request));
            order.setUserRole(CurrentUser.role(request));
        }
        EntityWrapper<OrdersEntity> ew = new EntityWrapper<OrdersEntity>();
		PageUtils page = ordersService.queryPage(params, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, order), params), params));
        return R.ok().put("data", page);
    }

    /**
     * 已完成商品订单列表
     * @param params
     * @param order
     * @param request
     * @return
     */
    @RequestMapping("/finishCommodity")
    public R delivery(@RequestParam Map<String, Object> params, OrdersEntity order, HttpServletRequest request){
        params = RequestQuery.sanitize(params, "id", "orderId", "goodName", "createdTime");
        order.setStatus(OrderStatus.COMPLETED.label());
        Long userId = CurrentUser.id(request);
        EntityWrapper<OrdersEntity> ew = new EntityWrapper<OrdersEntity>();
        PageUtils page = ordersService.queryDeliveryPage(params, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, order), params), params), userId, CurrentUser.role(request));
        return R.ok().put("data", page);
    }

    /**
     * 已完成资料订单列表
     * @param params
     * @param order
     * @param request
     * @return
     */
    @RequestMapping("/finishMaterial")
    public R delivery1(@RequestParam Map<String, Object> params, OrdersEntity order, HttpServletRequest request){
        params = RequestQuery.sanitize(params, "id", "orderId", "goodName", "createdTime");
        order.setStatus(OrderStatus.COMPLETED.label());
        Long userId = CurrentUser.id(request);
        EntityWrapper<OrdersEntity> ew = new EntityWrapper<OrdersEntity>();
        PageUtils page = ordersService.queryDeliveryMaterialPage(params, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, order), params), params), userId, CurrentUser.role(request));
        return R.ok().put("data", page);
    }

    /**
     * 商品订单
     * @param params
     * @param order
     * @param request
     * @return
     */
    @RequestMapping("/CommodityOrder")
    public R finishCommodityDelivery(@RequestParam Map<String, Object> params, OrdersEntity order, HttpServletRequest request){
        Long userId = CurrentUser.id(request);
        EntityWrapper<OrdersEntity> ew = new EntityWrapper<OrdersEntity>();
        PageUtils page = ordersService.queryFinishCommodityDeliveryPage(params, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, order), params), params), userId, CurrentUser.role(request));
        return R.ok().put("data", page);
    }

    /**
     * 资料订单
     * @param params
     * @param order
     * @param request
     * @return
     */
    @RequestMapping("/MaterialOrder")
    public R finishMaterialDelivery(@RequestParam Map<String, Object> params, OrdersEntity order, HttpServletRequest request){
        Long userId = CurrentUser.id(request);
        EntityWrapper<OrdersEntity> ew = new EntityWrapper<OrdersEntity>();
        PageUtils page = ordersService.queryFinishMaterialDeliveryPage(params, MPUtil.sort(MPUtil.between(MPUtil.likeOrEq(ew, order), params), params), userId, CurrentUser.role(request));
        return R.ok().put("data", page);
    }

	
    /**
     * 后端详情
     */
    @RequestMapping("/info/{id}")
    public R info(@PathVariable("id") Long id, HttpServletRequest request){
        OrdersEntity order = order(id, request);
        return R.ok().put("data", order);
    }

    /**
     * 前端详情
     */
    @RequestMapping("/detail/{id}")
    public R detail(@PathVariable("id") Long id, HttpServletRequest request){
        OrdersEntity order = order(id, request);
        return R.ok().put("data", order);
    }


    /**
     * 后端保存
     */
    @RequestMapping("/save")
    public R save(@Valid @RequestBody ResourceRequest.Order requestBody, HttpServletRequest request){
        return add(requestBody, request);
    }
    
    /**
     * 前端保存
     */
    @RequestMapping("/add")
    public R add(@Valid @RequestBody ResourceRequest.Order requestBody, HttpServletRequest request){
        throw new ApiException(400, "请使用 POST /orders/checkout 下单");
    }

    @PostMapping("/checkout")
    public R checkout(@Valid @RequestBody ResourceRequest.Checkout requestBody, HttpServletRequest request) {
        OrdersEntity order = orderCommandService.checkout(requestBody, request);
        String message = OrderStatus.PAID.label().equals(order.getStatus())
                ? "模拟余额支付成功，未连接真实支付渠道" : "下单成功，请使用模拟余额支付";
        return R.ok(message).put("data", order);
    }

    /**
     * 修改
     */
    @RequestMapping("/update")
    public R update(@Valid @RequestBody ResourceRequest.OrderUpdate requestBody, HttpServletRequest request){
        if (requestBody.getStatus() != null) {
            OrderStatus target = OrderStatus.fromLabel(requestBody.getStatus());
            String message = target == OrderStatus.PAID ? "模拟余额支付成功，未连接真实支付渠道"
                    : target == OrderStatus.REFUNDED ? "模拟退款成功，未连接真实支付渠道" : "订单状态更新成功";
            return R.ok(message).put("data", orderCommandService.changeStatus(
                    requestBody.getId(), requestBody.getStatus(), request));
        }
        if (requestBody.getAddressId() == null) {
            throw new ApiException(400, "请选择收货地址");
        }
        return R.ok().put("data", orderCommandService.updateAddress(requestBody.getId(), requestBody.getAddressId(), request));
    }

    /**
     * 删除
     */
    @RequestMapping("/delete")
    public R delete(@Valid @RequestBody ResourceRequest.Ids requestBody, HttpServletRequest request){
        for (Long id : requestBody.getIds()) {
            OrdersEntity order = order(id, request);
            if (!"未支付".equals(order.getStatus()) && !"待支付".equals(order.getStatus())
                    && !"已取消".equals(order.getStatus())) {
                throw new ApiException(403, "仅可删除待支付或已取消订单");
            }
        }
        for (Long id : requestBody.getIds()) {
            orderCheckoutDao.deleteOrder(id, CurrentUser.id(request), CurrentUser.role(request));
        }
        return R.ok();
    }

    private OrdersEntity order(Long id, HttpServletRequest request) {
        OrdersEntity order = orderCheckoutDao.findOrderById(id);
        if (order == null) throw new ApiException(404, "订单不存在");
        if (CurrentUser.isAdmin(request) || (CurrentUser.id(request).equals(order.getUserId())
                && CurrentUser.role(request).equals(order.getUserRole()))) {
            return order;
        }
        Long ownerId = null;
        String ownerRole = null;
        if ("commodity".equals(order.getTableName())) {
            CommodityEntity product = commodityService.selectById(order.getGoodId());
            ownerId = product == null ? null : product.getCreatedBy();
            ownerRole = product == null ? null : product.getOwnerRole();
        } else if ("material".equals(order.getTableName())) {
            MaterialEntity product = materialService.selectById(order.getGoodId());
            ownerId = product == null ? null : product.getCreatedBy();
            ownerRole = product == null ? null : product.getOwnerRole();
        }
        if (!CurrentUser.id(request).equals(ownerId) || !CurrentUser.role(request).equals(ownerRole)) {
            throw new ApiException(403, "无权访问该订单");
        }
        return order;
    }


}
