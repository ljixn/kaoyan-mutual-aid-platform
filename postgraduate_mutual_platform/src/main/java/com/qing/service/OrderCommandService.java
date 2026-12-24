package com.qing.service;

import com.qing.dao.OrderCheckoutDao;
import com.qing.domain.OrderStatus;
import com.qing.dto.ResourceRequest;
import com.qing.entity.AddressEntity;
import com.qing.entity.CommodityEntity;
import com.qing.entity.MaterialEntity;
import com.qing.entity.OrdersEntity;
import com.qing.entity.StudentEntity;
import com.qing.entity.TeacherEntity;
import com.qing.entity.UserBehaviorEntity;
import com.qing.security.ApiException;
import com.qing.security.CurrentUser;
import org.springframework.stereotype.Service;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.servlet.http.HttpServletRequest;
import java.math.BigDecimal;
import java.util.Date;
import java.util.Objects;
import java.util.UUID;

@Service
public class OrderCommandService {

    public static final String SIMULATED_PAYMENT = "SIMULATED_BALANCE";

    private final OrderCheckoutDao checkoutDao;
    private final UserBehaviorService userBehaviorService;
    private final TransactionTemplate transactionTemplate;

    public OrderCommandService(OrderCheckoutDao checkoutDao, UserBehaviorService userBehaviorService,
                               PlatformTransactionManager transactionManager) {
        this.checkoutDao = checkoutDao;
        this.userBehaviorService = userBehaviorService;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    public OrdersEntity checkout(ResourceRequest.Checkout request, HttpServletRequest servletRequest) {
        try {
            return transactionTemplate.execute(status -> doCheckout(request, servletRequest));
        } catch (DuplicateKeyException exception) {
            return transactionTemplate.execute(status -> {
                OrdersEntity duplicate = checkoutDao.findByIdempotencyKey(
                        CurrentUser.id(servletRequest), CurrentUser.role(servletRequest), request.getIdempotencyKey());
                if (duplicate == null) throw exception;
                requireSameCheckout(duplicate, request);
                return duplicate;
            });
        }
    }

    private OrdersEntity doCheckout(ResourceRequest.Checkout request, HttpServletRequest servletRequest) {
        Long userId = CurrentUser.id(servletRequest);
        String userRole = CurrentUser.role(servletRequest);
        OrdersEntity existing = checkoutDao.findByIdempotencyKey(userId, userRole, request.getIdempotencyKey());
        if (existing != null) {
            requireSameCheckout(existing, request);
            return existing;
        }
        AddressEntity address = checkoutDao.findOwnedAddress(request.getAddressId(), userId, userRole);
        if (address == null) {
            throw new ApiException(404, "收货地址不存在");
        }
        if (!Boolean.TRUE.equals(request.getPayNow())) {
            Product product = lockProduct(request.getTableName(), request.getGoodId());
            requirePurchasable(product, userId, userRole);
            Account account = lockAccount(userId, userRole);
            OrdersEntity order = newOrder(request, address, product, account.name,
                    requirePrice(product.price).multiply(BigDecimal.valueOf(request.getQuantity())), userId, userRole);
            order.setStatus(OrderStatus.PENDING_PAYMENT.label());
            order.setPaymentMethod(null);
            checkoutDao.insertOrder(order);
            return order;
        }
        Product product = lockProduct(request.getTableName(), request.getGoodId());
        requirePurchasable(product, userId, userRole);
        if (product.stock == null || product.stock < request.getQuantity()) {
            throw new ApiException(409, "库存不足");
        }
        Account account = lockAccount(userId, userRole);
        BigDecimal totalPrice = requirePrice(product.price).multiply(BigDecimal.valueOf(request.getQuantity()));
        if (debitAccount(userId, userRole, totalPrice) != 1) {
            throw new ApiException(400, "余额不足，请先充值");
        }
        if (deductStock(request.getTableName(), product.id, request.getQuantity()) != 1) {
            throw new ApiException(409, "库存不足，请重试");
        }
        OrdersEntity order = newOrder(request, address, product, account.name, totalPrice, userId, userRole);
        checkoutDao.insertOrder(order);
        recordPurchaseBehavior(order);
        return order;
    }

    private OrdersEntity newOrder(ResourceRequest.Checkout request, AddressEntity address, Product product,
                                  String userName, BigDecimal totalPrice, Long userId, String userRole) {
        OrdersEntity order = new OrdersEntity();
        order.setId(System.currentTimeMillis());
        order.setOrderId(UUID.randomUUID().toString().replace("-", ""));
        order.setTableName(request.getTableName());
        order.setUserId(userId);
        order.setUserRole(userRole);
        order.setUserName(userName);
        order.setGoodId(product.id);
        order.setGoodName(product.name);
        order.setPicture(product.picture);
        order.setPrice(product.price);
        order.setQuantity(request.getQuantity());
        order.setTotalPrice(totalPrice);
        order.setDetailAddress(address.getDetailAddress());
        order.setPhone(address.getPhone());
        order.setStatus(OrderStatus.PAID.label());
        order.setPaymentMethod(SIMULATED_PAYMENT);
        order.setIdempotencyKey(request.getIdempotencyKey());
        order.setAddressId(request.getAddressId());
        order.setDelFlag("1");
        order.setCreatedTime(new Date());
        return order;
    }

    @Transactional
    public OrdersEntity changeStatus(Long id, String targetLabel, HttpServletRequest request) {
        OrdersEntity order = requireOrder(id);
        Long operatorId = CurrentUser.id(request);
        String operatorRole = CurrentUser.role(request);
        boolean admin = CurrentUser.isAdmin(request);
        boolean buyer = operatorId.equals(order.getUserId()) && operatorRole.equals(order.getUserRole());
        OrderStatus target = OrderStatus.fromLabel(targetLabel);
        OrderStatus current = OrderStatus.fromStoredLabel(order.getStatus());
        if (current == target) {
            requireTransitionPermission(target, admin, buyer, isSeller(order, operatorId, operatorRole));
            return order;
        }
        if (!current.canTransitionTo(target)) {
            throw new ApiException(409, "订单状态不允许从" + current.label() + "变更为" + target.label());
        }
        if (target == OrderStatus.PAID) {
            if (!buyer) throw new ApiException(403, "仅买家可模拟支付该订单");
            Product product = lockProduct(order.getTableName(), order.getGoodId());
            if (current == OrderStatus.PENDING_PAYMENT) requirePurchasable(product, order.getUserId(), order.getUserRole());
            if (product.stock == null || product.stock < order.getQuantity()) throw new ApiException(409, "库存不足");
            lockAccount(order.getUserId(), order.getUserRole());
            if (debitAccount(order.getUserId(), order.getUserRole(), requirePrice(order.getTotalPrice())) != 1) {
                throw new ApiException(400, "余额不足，请先充值");
            }
            if (deductStock(order.getTableName(), product.id, order.getQuantity()) != 1) {
                throw new ApiException(409, "库存不足，请重试");
            }
        } else if (target == OrderStatus.SHIPPED || target == OrderStatus.REFUNDED) {
            boolean seller = isSeller(order, operatorId, operatorRole);
            requireTransitionPermission(target, admin, buyer, seller);
            if (target == OrderStatus.REFUNDED) {
                refund(order);
            }
        } else if (target == OrderStatus.COMPLETED) {
            lockProduct(order.getTableName(), order.getGoodId());
            requireTransitionPermission(target, admin, buyer, isSeller(order, operatorId, operatorRole));
        } else {
            requireTransitionPermission(target, admin, buyer, false);
        }
        if (checkoutDao.updateStatus(id, order.getStatus(), target.label()) != 1) {
            throw new ApiException(409, "订单状态已变化，请刷新后重试");
        }
        order.setStatus(target.label());
        if (OrderStatus.REFUNDED == target) order.setPaymentMethod("SIMULATED_REFUND");
        if (target == OrderStatus.PAID) {
            order.setPaymentMethod(SIMULATED_PAYMENT);
            recordPurchaseBehavior(order);
        }
        return order;
    }

    @Transactional
    public OrdersEntity updateAddress(Long id, Long addressId, HttpServletRequest request) {
        Long userId = CurrentUser.id(request);
        String userRole = CurrentUser.role(request);
        AddressEntity address = checkoutDao.findOwnedAddress(addressId, userId, userRole);
        if (address == null) throw new ApiException(404, "收货地址不存在");
        OrdersEntity order = requireOrder(id);
        if (!userId.equals(order.getUserId()) || !userRole.equals(order.getUserRole())) {
            throw new ApiException(403, "仅买家可修改收货地址");
        }
        OrderStatus current = OrderStatus.fromStoredLabel(order.getStatus());
        if (current != OrderStatus.PENDING_PAYMENT) {
            throw new ApiException(409, "仅待支付订单可修改收货地址");
        }
        if (checkoutDao.updateAddress(id, current.label(), userId, userRole, address.getPhone(), address.getDetailAddress()) != 1) {
            throw new ApiException(409, "订单状态已变化，请刷新后重试");
        }
        order.setPhone(address.getPhone());
        order.setDetailAddress(address.getDetailAddress());
        return order;
    }

    private boolean isSeller(OrdersEntity order, Long userId, String userRole) {
        Product product = lockProduct(order.getTableName(), order.getGoodId());
        return userId.equals(product.ownerId) && userRole.equals(product.ownerRole);
    }

    private Product lockProduct(String tableName, Long id) {
        if ("commodity".equals(tableName)) {
            CommodityEntity product = commodityForOrder(id);
            if (product == null) throw new ApiException(404, "商品不存在");
            return new Product(product.getId(), product.getName(), product.getPicture(), product.getPrice(),
                    product.getStock(), product.getCreatedBy(), product.getOwnerRole(), product.getStatus());
        }
        if ("material".equals(tableName)) {
            MaterialEntity product = materialForOrder(id);
            if (product == null) throw new ApiException(404, "资料不存在");
            return new Product(product.getId(), product.getTitle(), product.getPicture(), product.getPrice(),
                    product.getStock(), product.getCreatedBy(), product.getOwnerRole(), product.getStatus());
        }
        throw new ApiException(400, "商品类型不正确");
    }

    private CommodityEntity commodityForOrder(Long id) {
        CommodityEntity product = checkoutDao.findCommodityForUpdate(id);
        if (product == null) throw new ApiException(404, "商品不存在或已下架");
        return product;
    }

    private OrdersEntity requireOrder(Long id) {
        OrdersEntity order = checkoutDao.findOrderById(id);
        if (order == null) throw new ApiException(404, "订单不存在");
        return order;
    }

    private MaterialEntity materialForOrder(Long id) {
        MaterialEntity product = checkoutDao.findMaterialForUpdate(id);
        if (product == null) throw new ApiException(404, "资料不存在或已下架");
        return product;
    }

    private Account lockAccount(Long userId, String role) {
        if ("student".equals(role)) {
            StudentEntity user = checkoutDao.findStudentForUpdate(userId);
            if (user == null) throw new ApiException(404, "用户不存在");
            return new Account(user.getUserName());
        }
        if ("teacher".equals(role)) {
            TeacherEntity user = checkoutDao.findTeacherForUpdate(userId);
            if (user == null) throw new ApiException(404, "用户不存在");
            return new Account(user.getUserName());
        }
        throw new ApiException(403, "仅考生或教师可下单");
    }

    private int debitAccount(Long userId, String role, BigDecimal price) {
        if ("student".equals(role)) return checkoutDao.debitStudent(userId, price);
        if ("teacher".equals(role)) return checkoutDao.debitTeacher(userId, price);
        throw new ApiException(403, "仅考生或教师可下单");
    }

    private void requirePurchasable(Product product, Long buyerId, String buyerRole) {
        if (!"通过".equals(product.status)) throw new ApiException(409, "商品已下架或已售罄");
        if (buyerId.equals(product.ownerId) && buyerRole.equals(product.ownerRole)) {
            throw new ApiException(403, "不能购买自己发布的商品");
        }
    }

    private int deductStock(String tableName, Long id, int quantity) {
        int deducted = "commodity".equals(tableName) ? checkoutDao.deductCommodityStock(id, quantity)
                : checkoutDao.deductMaterialStock(id, quantity);
        if ("commodity".equals(tableName)) checkoutDao.markSoldOutCommodity(id);
        else checkoutDao.markSoldOutMaterial(id);
        return deducted;
    }

    private void refund(OrdersEntity order) {
        int restored = "commodity".equals(order.getTableName())
                ? checkoutDao.restoreCommodityStock(order.getGoodId(), order.getQuantity())
                : checkoutDao.restoreMaterialStock(order.getGoodId(), order.getQuantity());
        if (restored != 1) throw new ApiException(409, "商品不可用，无法回补库存");
        if ("student".equals(order.getUserRole())) {
            if (checkoutDao.findStudentForUpdate(order.getUserId()) == null
                    || checkoutDao.creditStudent(order.getUserId(), order.getTotalPrice()) != 1) {
                throw new ApiException(409, "买家账户不可用，无法退款");
            }
            return;
        }
        if ("teacher".equals(order.getUserRole())) {
            if (checkoutDao.findTeacherForUpdate(order.getUserId()) == null
                    || checkoutDao.creditTeacher(order.getUserId(), order.getTotalPrice()) != 1) {
                throw new ApiException(409, "买家账户不可用，无法退款");
            }
            return;
        }
        throw new ApiException(409, "买家角色无效，无法退款");
    }

    private BigDecimal requirePrice(BigDecimal price) {
        if (price == null || price.signum() < 0) throw new ApiException(409, "商品价格不正确");
        return price;
    }

    private void requireSameCheckout(OrdersEntity existing, ResourceRequest.Checkout request) {
        if (!Objects.equals(existing.getTableName(), request.getTableName())
                || !Objects.equals(existing.getGoodId(), request.getGoodId())
                || !Objects.equals(existing.getQuantity(), request.getQuantity())
                || !Objects.equals(existing.getAddressId(), request.getAddressId())
                || !Objects.equals(existing.getIdempotencyKey(), request.getIdempotencyKey())) {
            throw new ApiException(409, "幂等键已用于其他下单请求");
        }
    }

    private void requireTransitionPermission(OrderStatus target, boolean admin, boolean buyer, boolean seller) {
        if (admin) return;
        if (target == OrderStatus.PAID || target == OrderStatus.CANCELLED
                || target == OrderStatus.COMPLETED || target == OrderStatus.REFUNDED) {
            if (buyer) return;
        }
        if ((target == OrderStatus.SHIPPED || target == OrderStatus.REFUNDED) && seller) return;
        throw new ApiException(403, "无权执行该订单操作");
    }

    private void recordPurchaseBehavior(OrdersEntity order) {
        UserBehaviorEntity behaviorEntity = new UserBehaviorEntity();
        behaviorEntity.setUserId(order.getUserId());
        behaviorEntity.setResourceId(order.getGoodId());
        behaviorEntity.setResourceType(order.getTableName());
        behaviorEntity.setBehaviorType("purchase");
        behaviorEntity.setDelFlag("1");
        userBehaviorService.recordBehavior(behaviorEntity);
    }

    private static class Product {
        private final Long id;
        private final String name;
        private final String picture;
        private final BigDecimal price;
        private final Integer stock;
        private final Long ownerId;
        private final String ownerRole;
        private final String status;

        private Product(Long id, String name, String picture, BigDecimal price, Integer stock,
                        Long ownerId, String ownerRole, String status) {
            this.id = id;
            this.name = name;
            this.picture = picture;
            this.price = price;
            this.stock = stock;
            this.ownerId = ownerId;
            this.ownerRole = ownerRole;
            this.status = status;
        }
    }

    private static class Account {
        private final String name;

        private Account(String name) {
            this.name = name;
        }
    }
}
