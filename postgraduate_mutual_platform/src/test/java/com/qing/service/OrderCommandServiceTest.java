package com.qing.service;

import com.qing.dao.OrderCheckoutDao;
import com.qing.domain.OrderStatus;
import com.qing.dto.ResourceRequest;
import com.qing.entity.AddressEntity;
import com.qing.entity.CommodityEntity;
import com.qing.entity.OrdersEntity;
import com.qing.entity.StudentEntity;
import com.qing.security.ApiException;
import com.qing.security.CurrentUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionException;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class OrderCommandServiceTest {

    private OrderCheckoutDao checkoutDao;
    private UserBehaviorService userBehaviorService;
    private OrderCommandService commandService;
    private MockHttpServletRequest servletRequest;

    @BeforeEach
    void setUp() {
        checkoutDao = mock(OrderCheckoutDao.class);
        userBehaviorService = mock(UserBehaviorService.class);
        PlatformTransactionManager transactionManager = new PlatformTransactionManager() {
            @Override
            public TransactionStatus getTransaction(TransactionDefinition definition) throws TransactionException {
                return new SimpleTransactionStatus();
            }

            @Override
            public void commit(TransactionStatus status) throws TransactionException {
            }

            @Override
            public void rollback(TransactionStatus status) throws TransactionException {
            }
        };
        commandService = new OrderCommandService(checkoutDao, userBehaviorService, transactionManager);
        servletRequest = new MockHttpServletRequest();
        servletRequest.setAttribute(CurrentUser.USER_ID, 10L);
        servletRequest.setAttribute(CurrentUser.ROLE, "student");
    }

    @Test
    void pricesOnServerAndUsesSimulatedBalancePayment() {
        ResourceRequest.Checkout request = checkoutRequest();
        AddressEntity address = new AddressEntity();
        address.setPhone("13800138000");
        address.setDetailAddress("测试地址");
        when(checkoutDao.findOwnedAddress(30L, 10L, "student")).thenReturn(address);
        CommodityEntity product = new CommodityEntity();
        product.setId(20L);
        product.setName("考研数学");
        product.setPrice(new BigDecimal("29.90"));
        product.setStock(5);
        product.setCreatedBy(99L);
        product.setOwnerRole("student");
        product.setStatus("通过");
        when(checkoutDao.findCommodityForUpdate(20L)).thenReturn(product);
        StudentEntity student = new StudentEntity();
        student.setUserName("考生");
        when(checkoutDao.findStudentForUpdate(10L)).thenReturn(student);
        when(checkoutDao.debitStudent(10L, new BigDecimal("59.80"))).thenReturn(1);
        when(checkoutDao.deductCommodityStock(20L, 2)).thenReturn(1);

        commandService.checkout(request, servletRequest);

        ArgumentCaptor<OrdersEntity> captor = ArgumentCaptor.forClass(OrdersEntity.class);
        verify(checkoutDao).insertOrder(captor.capture());
        OrdersEntity order = captor.getValue();
        assertEquals(new BigDecimal("59.80"), order.getTotalPrice());
        assertEquals(OrderStatus.PAID.label(), order.getStatus());
        assertEquals(OrderCommandService.SIMULATED_PAYMENT, order.getPaymentMethod());
        assertEquals("request-001", order.getIdempotencyKey());
        verify(userBehaviorService).recordBehavior(any());
    }

    @Test
    void returnsExistingOrderWithoutDebitingAgain() {
        ResourceRequest.Checkout request = checkoutRequest();
        OrdersEntity existing = new OrdersEntity();
        existing.setTableName(request.getTableName());
        existing.setGoodId(request.getGoodId());
        existing.setQuantity(request.getQuantity());
        existing.setAddressId(request.getAddressId());
        existing.setIdempotencyKey(request.getIdempotencyKey());
        when(checkoutDao.findByIdempotencyKey(10L, "student", request.getIdempotencyKey())).thenReturn(existing);

        assertEquals(existing, commandService.checkout(request, servletRequest));

        verify(checkoutDao, never()).debitStudent(any(), any());
        verify(checkoutDao, never()).insertOrder(any());
    }

    @Test
    void rejectsIdempotencyKeyReuseForDifferentAddress() {
        ResourceRequest.Checkout request = checkoutRequest();
        OrdersEntity existing = new OrdersEntity();
        existing.setTableName(request.getTableName());
        existing.setGoodId(request.getGoodId());
        existing.setQuantity(request.getQuantity());
        existing.setAddressId(31L);
        existing.setIdempotencyKey(request.getIdempotencyKey());
        when(checkoutDao.findByIdempotencyKey(10L, "student", request.getIdempotencyKey())).thenReturn(existing);

        assertThrows(ApiException.class, () -> commandService.checkout(request, servletRequest));

        verify(checkoutDao, never()).debitStudent(any(), any());
    }

    @Test
    void rejectsCompletedOrderRefund() {
        OrdersEntity order = new OrdersEntity();
        order.setId(1L);
        order.setUserId(10L);
        order.setStatus("已完成");
        when(checkoutDao.findOrderById(1L)).thenReturn(order);

        assertThrows(ApiException.class, () -> commandService.changeStatus(1L, "已退款", servletRequest));

        verify(checkoutDao, never()).updateStatus(any(), any(), any());
    }

    @Test
    void createsPendingOrderWithoutDebiting() {
        ResourceRequest.Checkout request = checkoutRequest();
        request.setPayNow(false);
        when(checkoutDao.findOwnedAddress(30L, 10L, "student")).thenReturn(new AddressEntity());
        CommodityEntity product = new CommodityEntity();
        product.setId(20L);
        product.setName("考研数学");
        product.setPrice(new BigDecimal("29.90"));
        product.setStock(5);
        product.setCreatedBy(99L);
        product.setOwnerRole("student");
        product.setStatus("通过");
        when(checkoutDao.findCommodityForUpdate(20L)).thenReturn(product);
        when(checkoutDao.findStudentForUpdate(10L)).thenReturn(new StudentEntity());

        commandService.checkout(request, servletRequest);

        ArgumentCaptor<OrdersEntity> captor = ArgumentCaptor.forClass(OrdersEntity.class);
        verify(checkoutDao).insertOrder(captor.capture());
        assertEquals(OrderStatus.PENDING_PAYMENT.label(), captor.getValue().getStatus());
        verify(checkoutDao, never()).debitStudent(any(), any());
        verify(checkoutDao, never()).deductCommodityStock(any(), any(Integer.class));
    }

    @Test
    void sameNumericIdOfAnotherRoleIsNotRecognizedAsBuyer() {
        OrdersEntity order = new OrdersEntity();
        order.setId(1L);
        order.setUserId(10L);
        order.setUserRole("student");
        order.setStatus("待支付");
        order.setGoodId(20L);
        order.setTableName("commodity");
        when(checkoutDao.findOrderById(1L)).thenReturn(order);
        servletRequest.setAttribute(CurrentUser.ROLE, "teacher");

        ApiException error = assertThrows(ApiException.class,
                () -> commandService.changeStatus(1L, "已支付", servletRequest));

        assertEquals(403, error.getStatus().value());
        verify(checkoutDao, never()).debitTeacher(any(), any());
    }

    @Test
    void teacherRefundUsesTeacherBalanceEvenWhenStudentSharesSameId() {
        OrdersEntity order = new OrdersEntity();
        order.setId(1L);
        order.setUserId(10L);
        order.setUserRole("teacher");
        order.setGoodId(20L);
        order.setTableName("commodity");
        order.setQuantity(1);
        order.setTotalPrice(new BigDecimal("10.00"));
        order.setStatus("已支付");
        CommodityEntity product = new CommodityEntity();
        product.setId(20L);
        product.setCreatedBy(999L);
        product.setOwnerRole("student");
        when(checkoutDao.findOrderById(1L)).thenReturn(order);
        when(checkoutDao.findCommodityForUpdate(20L)).thenReturn(product);
        when(checkoutDao.findTeacherForUpdate(10L)).thenReturn(new com.qing.entity.TeacherEntity());
        when(checkoutDao.creditTeacher(10L, new BigDecimal("10.00"))).thenReturn(1);
        when(checkoutDao.restoreCommodityStock(20L, 1)).thenReturn(1);
        when(checkoutDao.updateStatus(1L, "已支付", "已退款")).thenReturn(1);
        servletRequest.setAttribute(CurrentUser.USER_ID, 999L);

        commandService.changeStatus(1L, "已退款", servletRequest);

        verify(checkoutDao).creditTeacher(10L, new BigDecimal("10.00"));
        verify(checkoutDao, never()).creditStudent(any(), any());
    }

    private ResourceRequest.Checkout checkoutRequest() {
        ResourceRequest.Checkout request = new ResourceRequest.Checkout();
        request.setTableName("commodity");
        request.setGoodId(20L);
        request.setQuantity(2);
        request.setAddressId(30L);
        request.setIdempotencyKey("request-001");
        return request;
    }
}
