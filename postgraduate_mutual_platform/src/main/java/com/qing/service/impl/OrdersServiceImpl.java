package com.qing.service.impl;

import com.baomidou.mybatisplus.mapper.EntityWrapper;
import com.baomidou.mybatisplus.mapper.Wrapper;
import com.baomidou.mybatisplus.plugins.Page;
import com.baomidou.mybatisplus.service.impl.ServiceImpl;
import com.qing.dao.OrdersDao;
import com.qing.entity.CommodityEntity;
import com.qing.entity.MaterialEntity;
import com.qing.entity.OrdersEntity;
import com.qing.entity.view.OrdersView;
import com.qing.service.CommodityService;
import com.qing.service.MaterialService;
import com.qing.service.OrdersService;
import com.qing.utils.PageUtils;
import com.qing.utils.Query;
import com.qing.dao.OrderCheckoutDao;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * @Author QingShuai
 * @Date 2023 05 04
 **/
@Service
public class OrdersServiceImpl extends ServiceImpl<OrdersDao, OrdersEntity> implements OrdersService {

    @Autowired
    private CommodityService commodityService;

    @Autowired
    private MaterialService  materialService;

    @Autowired
    private OrderCheckoutDao orderCheckoutDao;

    @Override
    public PageUtils queryPage(Map<String, Object> params, Wrapper<OrdersEntity> wrapper) {
        Page<OrdersView> page =new Query<OrdersView>(params).getPage();
        page.setRecords(baseMapper.selectListView(page,wrapper));
        PageUtils pageUtil = new PageUtils(page);
        return pageUtil;
    }

    @Override
    public PageUtils queryDeliveryPage(Map<String, Object> params, Wrapper<OrdersEntity> wrapper, Long userId, String userRole) {
        return querySellerCompletedPage(params, wrapper, "commodity", userId, userRole);
    }

    @Override
    public PageUtils queryFinishCommodityDeliveryPage(Map<String, Object> params, Wrapper<OrdersEntity> wrapper,
                                                      Long userId, String userRole) {
        Page<OrdersEntity> page =new Query<OrdersEntity>(params).getPage();
        EntityWrapper<CommodityEntity> products = new EntityWrapper<>();
        List<CommodityEntity> commodities = commodityService.selectList(
                products.eq("created_by", userId).eq("owner_role", userRole));
        List<OrdersEntity> orders = commodities.isEmpty() ? new ArrayList<>()
                : orderCheckoutDao.findSellerPaidOrders("commodity", userId, userRole);
        int fromIndex = Math.min((page.getCurrent() - 1) * page.getSize(), orders.size());
        int toIndex = Math.min(fromIndex + page.getSize(), orders.size());
        page.setRecords(orders.subList(fromIndex, toIndex));
        page.setTotal(orders.size());
        PageUtils pageUtil = new PageUtils(page);

        return pageUtil;
    }

    @Override
    public PageUtils queryFinishMaterialDeliveryPage(Map<String, Object> params, Wrapper<OrdersEntity> wrapper,
                                                     Long userId, String userRole) {
        Page<OrdersEntity> page =new Query<OrdersEntity>(params).getPage();
        EntityWrapper<MaterialEntity> products = new EntityWrapper<>();
        List<MaterialEntity> materials = materialService.selectList(
                products.eq("created_by", userId).eq("owner_role", userRole));
        List<OrdersEntity> orders = materials.isEmpty() ? new ArrayList<>()
                : orderCheckoutDao.findSellerPaidOrders("material", userId, userRole);
        int fromIndex = Math.min((page.getCurrent() - 1) * page.getSize(), orders.size());
        int toIndex = Math.min(fromIndex + page.getSize(), orders.size());
        page.setRecords(orders.subList(fromIndex, toIndex));
        page.setTotal(orders.size());
        PageUtils pageUtil = new PageUtils(page);

        return pageUtil;
    }

    @Override
    public PageUtils queryDeliveryMaterialPage(Map<String, Object> params, Wrapper<OrdersEntity> wrapper,
                                               Long userId, String userRole) {
        return querySellerCompletedPage(params, wrapper, "material", userId, userRole);
    }

    private PageUtils querySellerCompletedPage(Map<String, Object> params, Wrapper<OrdersEntity> wrapper,
                                               String tableName, Long userId, String userRole) {
        Page<OrdersView> page = new Query<OrdersView>(params).getPage();
        page.setRecords(baseMapper.selectSellerCompletedOrders(page, tableName, userId, userRole, wrapper));
        return new PageUtils(page);
    }
}
