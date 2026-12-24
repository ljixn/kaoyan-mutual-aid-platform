package com.qing.dao;

import com.qing.entity.AddressEntity;
import com.qing.entity.CommodityEntity;
import com.qing.entity.MaterialEntity;
import com.qing.entity.OrdersEntity;
import com.qing.entity.StudentEntity;
import com.qing.entity.TeacherEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.math.BigDecimal;
import java.util.List;

@Mapper
public interface OrderCheckoutDao {

    OrdersEntity findByIdempotencyKey(@Param("userId") Long userId, @Param("userRole") String userRole,
                                      @Param("key") String key);

    AddressEntity findOwnedAddress(@Param("id") Long id, @Param("userId") Long userId,
                                   @Param("userRole") String userRole);

    CommodityEntity findCommodityForUpdate(@Param("id") Long id);

    MaterialEntity findMaterialForUpdate(@Param("id") Long id);

    StudentEntity findStudentForUpdate(@Param("id") Long id);

    TeacherEntity findTeacherForUpdate(@Param("id") Long id);

    int debitStudent(@Param("id") Long id, @Param("amount") BigDecimal amount);

    int debitTeacher(@Param("id") Long id, @Param("amount") BigDecimal amount);

    int creditStudent(@Param("id") Long id, @Param("amount") BigDecimal amount);

    int creditTeacher(@Param("id") Long id, @Param("amount") BigDecimal amount);

    int deductCommodityStock(@Param("id") Long id, @Param("quantity") int quantity);

    int deductMaterialStock(@Param("id") Long id, @Param("quantity") int quantity);

    int restoreCommodityStock(@Param("id") Long id, @Param("quantity") int quantity);

    int restoreMaterialStock(@Param("id") Long id, @Param("quantity") int quantity);

    int updateStatus(@Param("id") Long id, @Param("previousStatus") String previousStatus,
                     @Param("targetStatus") String targetStatus);

    int updateAddress(@Param("id") Long id, @Param("previousStatus") String previousStatus,
                      @Param("userId") Long userId, @Param("userRole") String userRole,
                      @Param("phone") String phone, @Param("detailAddress") String detailAddress);

    int insertOrder(OrdersEntity order);

    OrdersEntity findOrderById(@Param("id") Long id);

    List<OrdersEntity> findSellerPaidOrders(@Param("tableName") String tableName, @Param("sellerId") Long sellerId,
                                            @Param("sellerRole") String sellerRole);

    int deleteOrder(@Param("id") Long id, @Param("userId") Long userId, @Param("userRole") String userRole);

    int markSoldOutCommodity(@Param("id") Long id);

    int markSoldOutMaterial(@Param("id") Long id);
}
