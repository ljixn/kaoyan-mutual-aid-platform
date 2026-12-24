package com.qing.integration;

import com.qing.dto.ResourceRequest;
import com.qing.entity.OrdersEntity;
import com.qing.entity.RecommendationEntity;
import com.qing.security.ApiException;
import com.qing.security.CurrentUser;
import com.qing.service.OrderCommandService;
import com.qing.service.RecommendationResultStore;
import com.qing.service.RecommendationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ContextConfiguration(initializers = MySqlTestDatabase.Initializer.class)
@ExtendWith(MySqlTestDatabase.AvailableCondition.class)
class MySqlOrderRecommendationIT {

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private OrderCommandService orderCommandService;
    @Autowired
    private RecommendationResultStore resultStore;
    @Autowired
    private RecommendationService recommendationService;
    @Autowired
    private MockMvc mockMvc;
    private ExecutorService pool;

    @BeforeEach
    void setUp() {
        if (pool != null) {
            pool.shutdownNow();
            pool = null;
        }
        jdbc.update("DELETE FROM user_behavior");
        jdbc.update("DELETE FROM `order`");
        jdbc.update("DELETE FROM token");
        jdbc.update("DELETE FROM address");
        jdbc.update("DELETE FROM commodity");
        jdbc.update("DELETE FROM material");
        jdbc.update("DELETE FROM cart");
        jdbc.update("DELETE FROM teacher");
        jdbc.update("DELETE FROM recommendation");
        jdbc.update("DELETE FROM recommendation_batch");
        jdbc.update("DELETE FROM user_rating");
        jdbc.update("DELETE FROM student");
        jdbc.update("INSERT INTO student (id,user_name,account,password,phone,money,created_time,status,del_flag) "
                + "VALUES (999,'卖家','seller','unused','13800000000',0,NOW(),'1','1')");
        addBuyer(10L, "100.00");
        jdbc.update("INSERT INTO commodity (id,name,price,stock,created_by,created_time,status,del_flag) "
                + "VALUES (20,'脱敏测试书',10,5,999,NOW(),'通过','1')");
    }

    @Test
    void rejectsAnotherUsersAddressWithoutCreatingAnOrder() {
        ResourceRequest.Checkout request = checkout(10L, "different-address");
        request.setAddressId(9999L);
        assertApi(404, () -> orderCommandService.checkout(request, request(10L)));
        assertEquals(0, count("order"));
        assertEquals(0, money(10L).compareTo(new BigDecimal("100.00")));
        assertEquals(5, stock());
    }

    @Test
    void httpLayerRejectsReadingAnotherUsersOrder() throws Exception {
        OrdersEntity order = orderCommandService.checkout(checkout(10L, "private-order"), request(10L));
        addBuyer(11L, "100.00");
        jdbc.update("INSERT INTO token (user_id,account,table_name,role,token,expired_time,created_time) "
                + "VALUES (11,'other','student','student','other-user-token',DATE_ADD(NOW(),INTERVAL 1 HOUR),NOW())");
        mockMvc.perform(get("/orders/detail/{id}", order.getId()).header("Token", "other-user-token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void logoutRequiresAuthenticationAndRevokesTheStudentToken() throws Exception {
        mockMvc.perform(post("/student/logout")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/teacher/logout")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/admin/logout")).andExpect(status().isUnauthorized());

        String[][] sessions = {
                {"10", "student", "/student/logout", "student-logout-token"},
                {"20", "teacher", "/teacher/logout", "teacher-logout-token"},
                {"30", "admin", "/admin/logout", "admin-logout-token"}
        };
        for (String[] session : sessions) {
            jdbc.update("INSERT INTO token (user_id,account,table_name,role,token,expired_time,created_time) "
                            + "VALUES (?, 'test-user', ?, ?, ?, DATE_ADD(NOW(),INTERVAL 1 HOUR),NOW())",
                    Long.valueOf(session[0]), session[1], session[1], session[3]);
        }

        mockMvc.perform(post("/teacher/logout").header("Token", "student-logout-token"))
                .andExpect(status().isForbidden());
        for (String[] session : sessions) {
            mockMvc.perform(post(session[2]).header("Token", session[3]))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(0));
            mockMvc.perform(post(session[2]).header("Token", session[3]))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Test
    void invalidOrExpiredTokenAllowsPublicBrowsingButStillRejectsProtectedApis() throws Exception {
        mockMvc.perform(get("/commodity/list").header("Token", "expired-or-unknown-token"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));
        mockMvc.perform(get("/commodity/detail/{id}", 20L).header("Token", "expired-or-unknown-token"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/student/session").header("Token", "expired-or-unknown-token"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/student/logout").header("Token", "expired-or-unknown-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void repeatedCheckoutReturnsTheOriginalOrderAndDebitsOnce() {
        ResourceRequest.Checkout request = checkout(10L, "same-request");
        OrdersEntity first = orderCommandService.checkout(request, request(10L));
        OrdersEntity second = orderCommandService.checkout(request, request(10L));
        assertEquals(first.getId(), second.getId());
        assertEquals(1, count("order"));
        assertEquals(0, money(10L).compareTo(new BigDecimal("90.00")));
        assertEquals(4, stock());
        assertEquals(1, count("user_behavior"));
    }

    @Test
    void concurrentSameIdempotencyKeyStillCreatesOneOrder() throws Exception {
        ResourceRequest.Checkout request = checkout(10L, "concurrent-same-request");
        List<Callable<OrdersEntity>> calls = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            calls.add(() -> orderCommandService.checkout(request, request(10L)));
        }
        List<OrdersEntity> results = run(calls);
        for (OrdersEntity result : results) {
            assertEquals(results.get(0).getId(), result.getId());
        }
        assertEquals(1, count("order"));
        assertEquals(0, money(10L).compareTo(new BigDecimal("90.00")));
        assertEquals(4, stock());
    }

    @Test
    void insufficientBalanceRollsBackOrderAndStock() {
        jdbc.update("UPDATE student SET money = 1 WHERE id = 10");
        assertApi(400, () -> orderCommandService.checkout(checkout(10L, "insufficient"), request(10L)));
        assertEquals(0, count("order"));
        assertEquals(0, money(10L).compareTo(new BigDecimal("1.00")));
        assertEquals(5, stock());
        assertEquals(0, count("user_behavior"));
    }

    @Test
    void materialPurchaseRecordsDeduplicatedBehaviorInRealMySql() {
        jdbc.update("INSERT INTO material (id,title,price,stock,created_by,created_time,status,del_flag) "
                + "VALUES (25,'考研资料购买测试',10,3,999,NOW(),'通过','1')");
        ResourceRequest.Checkout request = checkout(10L, "material-purchase-behavior");
        request.setTableName("material");
        request.setGoodId(25L);

        OrdersEntity order = orderCommandService.checkout(request, request(10L));

        assertEquals("已支付", order.getStatus());
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM user_behavior WHERE user_id=10 "
                + "AND resource_id=25 AND resource_type='material' AND behavior_type='purchase' AND del_flag='1'", Integer.class));
        assertEquals(2, jdbc.queryForObject("SELECT stock FROM material WHERE id=25", Integer.class));
        assertEquals(0, money(10L).compareTo(new BigDecimal("90.00")));
    }

    @Test
    void cartSaveWritesRequiredAuditColumnsAndRole() throws Exception {
        jdbc.update("INSERT INTO token (user_id,account,table_name,role,token,expired_time,created_time) "
                + "VALUES (10,'buyer10','student','student','cart-save-token',DATE_ADD(NOW(),INTERVAL 1 HOUR),NOW())");

        mockMvc.perform(post("/cart/save").header("Token", "cart-save-token")
                        .contentType("application/json;charset=UTF-8")
                        .content("{\"tableName\":\"commodity\",\"goodId\":20,\"quantity\":1}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(0));

        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM cart WHERE user_id=10 "
                + "AND user_role='student' AND del_flag='1' AND created_time IS NOT NULL", Integer.class));
    }

    @Test
    void adminListPagesDefaultSortByIdDoNotReturn400() throws Exception {
        jdbc.update("INSERT INTO admin (id,user_name,account,password,email,phone,created_time,status,del_flag) "
                + "VALUES (777,'管理员','admin777','unused','admin777@example.invalid','13800000777',NOW(),'1','1')");
        jdbc.update("INSERT INTO token (user_id,account,table_name,role,token,expired_time,created_time) "
                + "VALUES (777,'admin777','admin','admin','admin-list-sort-token',DATE_ADD(NOW(),INTERVAL 1 HOUR),NOW())");

        for (String url : new String[]{"/material/page", "/material/list", "/commodity/page", "/commodity/list", "/orders/page"}) {
            mockMvc.perform(get(url).header("Token", "admin-list-sort-token")
                            .param("page", "1").param("limit", "10").param("sort", "id").param("order", "desc"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(0));
        }
    }

    @Test
    void concurrentPurchasesNeverOversellOrOverdraw() throws Exception {
        List<Callable<OrdersEntity>> calls = new ArrayList<>();
        for (long userId = 10; userId < 20; userId++) {
            if (userId != 10) addBuyer(userId, "100.00");
            long buyerId = userId;
            calls.add(() -> orderCommandService.checkout(checkout(buyerId, "race-" + buyerId), request(buyerId)));
        }
        int successful = 0;
        for (Future<OrdersEntity> future : start(calls)) {
            try {
                future.get(30, TimeUnit.SECONDS);
                successful++;
            } catch (java.util.concurrent.ExecutionException exception) {
                assertTrue(exception.getCause() instanceof ApiException);
                assertEquals(409, ((ApiException) exception.getCause()).getStatus().value());
            }
        }
        assertEquals(5, successful);
        assertEquals(5, count("order"));
        assertEquals(0, stock());
        assertEquals(0, jdbc.queryForObject("SELECT COALESCE(SUM(100-money),0) FROM student WHERE id BETWEEN 10 AND 19",
                BigDecimal.class).compareTo(new BigDecimal("50.00")));
    }

    @Test
    void recommendationBoundaryAndAtomicBatchPublicationUseRealMySql() {
        assertTrue(recommendationService.getCollaborativeRecommendations(10L, 10).isEmpty());
        RecommendationEntity old = recommendation(1L, 20L, 0.9, "old-batch");
        resultStore.publish(10L, "old-batch", Collections.singletonList(old));
        RecommendationEntity replacement = recommendation(2L, 21L, 0.8, "new-batch");
        resultStore.publish(10L, "new-batch", Collections.singletonList(replacement));
        List<RecommendationEntity> active = recommendationService.getUserRecommendations(10L, 10);
        assertEquals(1, active.size());
        assertEquals("new-batch", active.get(0).getBatchId());
        assertEquals(21L, active.get(0).getResourceId());
        assertNotEquals(old.getId(), active.get(0).getId());

        resultStore.publish(10L, "empty-batch", Collections.emptyList());
        assertTrue(recommendationService.getUserRecommendations(10L, 10).isEmpty());
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM recommendation_batch WHERE user_id=10 AND status='ACTIVE'", Integer.class));
    }

    @Test
    void sellerRefundPersistsRefundPaymentMethodAndRestoresBalanceAndStock() {
        OrdersEntity order = orderCommandService.checkout(checkout(10L, "refund-me"), request(10L));
        assertEquals("SIMULATED_BALANCE", paymentMethod(order.getId()));
        assertEquals(4, stock());

        OrdersEntity refunded = orderCommandService.changeStatus(order.getId(), "已退款", request(999L));

        assertEquals("已退款", refunded.getStatus());
        assertEquals("SIMULATED_REFUND", paymentMethod(order.getId()));
        assertEquals("SIMULATED_REFUND", refunded.getPaymentMethod());
        assertEquals(0, money(10L).compareTo(new BigDecimal("100.00")));
        assertEquals(5, stock());
    }

    @Test
    void sameNumericIdAcrossRolesCannotMixOrdersAddressesCartsContentOrRefunds() throws Exception {
        jdbc.update("INSERT INTO teacher (id,user_name,account,password,email,phone,money,created_time,status,del_flag) "
                + "VALUES (10,'同名教师','teacher10','unused','teacher10@example.invalid','13900000000',200,NOW(),'1','1')");
        jdbc.update("INSERT INTO address (id,user_id,user_role,user_name,phone,user_phone,detail_address,is_default,created_time,del_flag) "
                + "VALUES (310,10,'teacher','同名教师','13900000000','13900000000','教师地址','是',NOW(),'1')");
        jdbc.update("INSERT INTO commodity (id,name,price,stock,created_by,owner_role,created_time,status,del_flag) VALUES "
                + "(50,'学生同号商品',10,5,10,'student',NOW(),'通过','1'),"
                + "(51,'教师同号商品',10,5,10,'teacher',NOW(),'通过','1')");
        jdbc.update("INSERT INTO cart (id,user_id,user_role,good_id,good_name,quantity,del_flag,table_name,created_time) VALUES "
                + "(401,10,'student',20,'学生购物车',1,'1','commodity',NOW()),"
                + "(402,10,'teacher',20,'教师购物车',1,'1','commodity',NOW())");
        jdbc.update("INSERT INTO token (user_id,account,table_name,role,token,expired_time,created_time) VALUES "
                + "(10,'student10','student','student','shared-student-token',DATE_ADD(NOW(),INTERVAL 1 HOUR),NOW()),"
                + "(10,'teacher10','teacher','teacher','shared-teacher-token',DATE_ADD(NOW(),INTERVAL 1 HOUR),NOW())");

        ResourceRequest.Checkout crossAddress = checkout(10L, "cross-role-address");
        crossAddress.setAddressId(30L);
        assertApi(404, () -> orderCommandService.checkout(crossAddress, request(10L, "teacher")));
        assertEquals(0, money("teacher", 10L).compareTo(new BigDecimal("200.00")));

        OrdersEntity studentOrder = orderCommandService.checkout(checkout(10L, "student-order"), request(10L, "student"));
        assertEquals("student", studentOrder.getUserRole());

        ResourceRequest.Checkout teacherBuy = checkout(10L, "teacher-order");
        teacherBuy.setAddressId(310L);
        OrdersEntity teacherOrder = orderCommandService.checkout(teacherBuy, request(10L, "teacher"));
        assertEquals("teacher", teacherOrder.getUserRole());

        ResourceRequest.Checkout crossRoleSelfProduct = checkout(10L, "teacher-buys-same-id-student-product");
        crossRoleSelfProduct.setAddressId(310L);
        crossRoleSelfProduct.setGoodId(50L);
        orderCommandService.checkout(crossRoleSelfProduct, request(10L, "teacher"));

        mockMvc.perform(get("/orders/list").header("Token", "shared-student-token"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.list[0].id").value(studentOrder.getId()))
                .andExpect(jsonPath("$.data.list[0].userRole").value("student"));
        mockMvc.perform(get("/orders/list").header("Token", "shared-teacher-token"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.list[0].userRole").value("teacher"))
                .andExpect(jsonPath("$.data.list[1].userRole").value("teacher"));
        mockMvc.perform(get("/orders/detail/{id}", studentOrder.getId()).header("Token", "shared-teacher-token"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/address/detail/{id}", 30L).header("Token", "shared-teacher-token"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/cart/detail/{id}", 401L).header("Token", "shared-teacher-token"))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/cart/list").header("Token", "shared-teacher-token"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.list[0].id").value(402L));
        mockMvc.perform(get("/commodity/page").header("Token", "shared-teacher-token"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.list[0].id").value(51L));
        mockMvc.perform(post("/commodity/update/{id}", 50L).header("Token", "shared-teacher-token"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/commodity/update/{id}", 51L).header("Token", "shared-teacher-token"))
                .andExpect(status().isOk());

        orderCommandService.changeStatus(teacherOrder.getId(), "已退款", request(999L, "student"));

        assertEquals(0, money("student", 10L).compareTo(new BigDecimal("90.00")));
        assertEquals(0, money("teacher", 10L).compareTo(new BigDecimal("190.00")));
        assertEquals("SIMULATED_REFUND", paymentMethod(teacherOrder.getId()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"commodity", "material"})
    void sellerCompletedListsReturnOwnedOrdersWithFilteringAndPagination(String tableName) throws Exception {
        jdbc.update("INSERT INTO commodity (id,name,price,stock,created_by,created_time,status,del_flag) VALUES "
                + "(21,'其他卖家商品',10,5,888,NOW(),'通过','1'),"
                + "(22,'已下架但无订单',10,5,999,NOW(),'已下架','1'),"
                + "(23,'尚未完成交易',10,5,999,NOW(),'通过','1'),"
                + "(24,'已售罄商品',10,0,999,NOW(),'已购买','1')");
        jdbc.update("INSERT INTO material (id,title,price,stock,created_by,created_time,status,del_flag) VALUES "
                + "(20,'当前资料名称',10,5,999,NOW(),'通过','1'),"
                + "(21,'其他卖家资料',10,5,888,NOW(),'通过','1'),"
                + "(22,'已下架但无订单',10,5,999,NOW(),'已下架','1'),"
                + "(23,'尚未完成交易',10,5,999,NOW(),'通过','1'),"
                + "(24,'已售罄资料',10,0,999,NOW(),'已购买','1')");
        for (String resourceType : Arrays.asList("commodity", "material")) {
            int orderIdBase = "commodity".equals(resourceType) ? 100 : 200;
            addSellerOrder(orderIdBase + 1, resourceType, 20, "已完成", "1");
            addSellerOrder(orderIdBase + 2, resourceType, 20, "已完成", "1");
            addSellerOrder(orderIdBase + 3, resourceType, 24, "已完成", "1");
            addSellerOrder(orderIdBase + 4, resourceType, 21, "已完成", "1");
            addSellerOrder(orderIdBase + 5, resourceType, 20, "已完成", "0");
            addSellerOrder(orderIdBase + 6, resourceType, 23, "已支付", "1");
            addSellerOrder(orderIdBase + 7, resourceType, 23, "已发货", "1");
            addSellerOrder(orderIdBase + 8, resourceType, 23, "已退款", "1");
        }
        jdbc.update("INSERT INTO token (user_id,account,table_name,role,token,expired_time,created_time) VALUES "
                + "(999,'seller','student','student','seller-list-token',DATE_ADD(NOW(),INTERVAL 1 HOUR),NOW()),"
                + "(10,'buyer10','student','student','empty-seller-token',DATE_ADD(NOW(),INTERVAL 1 HOUR),NOW())");
        String endpoint = "commodity".equals(tableName) ? "/orders/finishCommodity" : "/orders/finishMaterial";
        int firstOrderId = "commodity".equals(tableName) ? 101 : 201;

        mockMvc.perform(get(endpoint).header("Token", "seller-list-token")
                        .param("tableName", tableName).param("page", "1").param("limit", "2")
                        .param("sort", "id").param("order", "asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.total").value(3))
                .andExpect(jsonPath("$.data.totalPage").value(2))
                .andExpect(jsonPath("$.data.list", hasSize(2)))
                .andExpect(jsonPath("$.data.list[0].id").value(firstOrderId))
                .andExpect(jsonPath("$.data.list[1].id").value(firstOrderId + 1))
                .andExpect(jsonPath("$.data.list[0].tableName").value(tableName))
                .andExpect(jsonPath("$.data.list[0].goodName").value("snapshot-20"))
                .andExpect(jsonPath("$.data.list[0].picture").value("snapshot.png"))
                .andExpect(jsonPath("$.data.list[0].quantity").value(2))
                .andExpect(jsonPath("$.data.list[0].totalPrice").value(20.0))
                .andExpect(jsonPath("$.data.list[0].status").value("已完成"));
        mockMvc.perform(get(endpoint).header("Token", "seller-list-token")
                        .param("page", "2").param("limit", "2").param("sort", "id").param("order", "asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(3))
                .andExpect(jsonPath("$.data.list", hasSize(1)))
                .andExpect(jsonPath("$.data.list[0].id").value(firstOrderId + 2));
        mockMvc.perform(get(endpoint).header("Token", "seller-list-token").param("goodName", "%snapshot-20%"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(2))
                .andExpect(jsonPath("$.data.list", hasSize(2)));
        mockMvc.perform(get(endpoint).header("Token", "seller-list-token")
                        .param("orderId", "%history-" + firstOrderId + "%"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.list[0].id").value(firstOrderId));
        mockMvc.perform(get(endpoint).header("Token", "empty-seller-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(0))
                .andExpect(jsonPath("$.data.list", hasSize(0)));
        mockMvc.perform(get(endpoint).header("Token", "seller-list-token").param("sort", "id desc, user_id"))
                .andExpect(status().isBadRequest());
    }

    private void addSellerOrder(int id, String tableName, int goodId, String status, String delFlag) {
        jdbc.update("INSERT INTO `order` (id,order_id,table_name,user_id,user_name,phone,good_id,good_name,picture,"
                        + "quantity,total_price,price,status,idempotency_key,payment_method,detail_address,created_time,del_flag) "
                        + "VALUES (?,?,?,10,'买家10','13800000000',?,?,'snapshot.png',2,20,10,?,?,'SIMULATED_BALANCE','脱敏测试地址',NOW(),?)",
                id, "history-" + id, tableName, goodId, "snapshot-" + goodId, status, "seller-list-" + id, delFlag);
    }

    private String paymentMethod(Long orderId) {
        return jdbc.queryForObject("SELECT payment_method FROM `order` WHERE id = ?", String.class, orderId);
    }

    private RecommendationEntity recommendation(long id, long resourceId, double score, String batchId) {
        RecommendationEntity entity = new RecommendationEntity();
        entity.setId(id);
        entity.setUserId(10L);
        entity.setResourceId(resourceId);
        entity.setResourceType("material");
        entity.setScore(score);
        entity.setRecommendTime(new Date());
        entity.setRecommendType("cold_start");
        entity.setDelFlag("1");
        entity.setBatchId(batchId);
        return entity;
    }

    private void addBuyer(long id, String balance) {
        jdbc.update("INSERT INTO student (id,user_name,account,password,phone,money,created_time,status,del_flag) "
                + "VALUES (?,?,?,'unused','13800000000',?,NOW(),'1','1')", id, "买家" + id, "buyer" + id, new BigDecimal(balance));
        jdbc.update("INSERT INTO address (id,user_id,user_name,phone,user_phone,detail_address,is_default,created_time,del_flag) "
                + "VALUES (?,?,?,'13800000000','13800000000','脱敏测试地址','是',NOW(),'1')", id + 20, id, "买家" + id);
    }

    private ResourceRequest.Checkout checkout(long userId, String key) {
        ResourceRequest.Checkout request = new ResourceRequest.Checkout();
        request.setTableName("commodity");
        request.setGoodId(20L);
        request.setQuantity(1);
        request.setAddressId(userId + 20);
        request.setIdempotencyKey(key);
        request.setPayNow(true);
        return request;
    }

    private MockHttpServletRequest request(long userId) {
        return request(userId, "student");
    }

    private MockHttpServletRequest request(long userId, String role) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setAttribute(CurrentUser.USER_ID, userId);
        request.setAttribute(CurrentUser.ROLE, role);
        return request;
    }

    private BigDecimal money(long userId) {
        return money("student", userId);
    }

    private BigDecimal money(String table, long userId) {
        return jdbc.queryForObject("SELECT money FROM " + table + " WHERE id = ?", BigDecimal.class, userId);
    }

    private int stock() {
        return jdbc.queryForObject("SELECT stock FROM commodity WHERE id = 20", Integer.class);
    }

    private int count(String table) {
        String allowedTable = "order".equals(table) ? "`order`" : table;
        return jdbc.queryForObject("SELECT COUNT(*) FROM " + allowedTable, Integer.class);
    }

    private void assertApi(int expected, Runnable action) {
        try {
            action.run();
        } catch (ApiException exception) {
            assertEquals(expected, exception.getStatus().value());
            return;
        }
        throw new AssertionError("Expected ApiException " + expected);
    }

    private List<OrdersEntity> run(List<Callable<OrdersEntity>> calls) throws Exception {
        List<OrdersEntity> results = new ArrayList<>();
        for (Future<OrdersEntity> future : start(calls)) {
            results.add(future.get(30, TimeUnit.SECONDS));
        }
        return results;
    }

    private List<Future<OrdersEntity>> start(List<Callable<OrdersEntity>> calls) throws Exception {
        pool = Executors.newFixedThreadPool(calls.size());
        CountDownLatch ready = new CountDownLatch(calls.size());
        CountDownLatch start = new CountDownLatch(1);
        List<Future<OrdersEntity>> futures = new ArrayList<>();
        try {
            for (Callable<OrdersEntity> call : calls) {
                futures.add(pool.submit(() -> {
                    ready.countDown();
                    start.await(10, TimeUnit.SECONDS);
                    return call.call();
                }));
            }
            assertTrue(ready.await(20, TimeUnit.SECONDS));
            start.countDown();
            return futures;
        } catch (Exception exception) {
            pool.shutdown();
            throw exception;
        }
    }

    @org.junit.jupiter.api.AfterEach
    void closeExecutor() {
        if (pool != null) {
            pool.shutdownNow();
        }
    }
}
