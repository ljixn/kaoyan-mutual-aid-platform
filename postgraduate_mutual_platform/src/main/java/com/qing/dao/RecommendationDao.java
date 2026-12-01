package com.qing.dao;

import com.baomidou.mybatisplus.mapper.BaseMapper;
import com.qing.entity.RecommendationEntity;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

/**
 * 推荐结果DAO
 */
public interface RecommendationDao extends BaseMapper<RecommendationEntity> {
    
    /**
     * 获取用户的推荐列表
     */
    List<RecommendationEntity> getUserRecommendations(@Param("userId") Long userId, @Param("limit") Integer limit);
    
    @Select("SELECT id FROM material WHERE status = '通过' AND (del_flag = '1' OR del_flag IS NULL)")
    List<Long> findMaterialIds();

    List<com.qing.entity.MaterialEntity> findMaterialsByIds(@Param("ids") List<Long> ids);

    @Select("SELECT id FROM student WHERE del_flag = '1' OR del_flag IS NULL")
    List<Long> findActiveUserIds();

    int insertBatch(@Param("recommendations") List<RecommendationEntity> recommendations);

    @Insert("INSERT INTO recommendation_batch (id, user_id, status, item_count, created_time) "
            + "VALUES (#{batchId}, #{userId}, 'BUILDING', 0, NOW())")
    int createBatch(@Param("batchId") String batchId, @Param("userId") Long userId);

    @Update("UPDATE recommendation_batch SET status = 'ACTIVE', item_count = #{itemCount} WHERE id = #{batchId}")
    int activateBatch(@Param("batchId") String batchId, @Param("itemCount") int itemCount);

    @Update("UPDATE recommendation_batch SET status = 'REPLACED' WHERE user_id = #{userId} "
            + "AND status = 'ACTIVE' AND id != #{batchId}")
    int replacePreviousBatch(@Param("batchId") String batchId, @Param("userId") Long userId);

    @org.apache.ibatis.annotations.Delete("DELETE FROM recommendation WHERE user_id = #{userId} AND batch_id != #{batchId}")
    int deleteInactiveUserRecommendations(@Param("batchId") String batchId, @Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM material WHERE status = '通过' AND (del_flag = '1' OR del_flag IS NULL)")
    long countMaterials();

    @Select("SELECT COUNT(*) FROM user_rating WHERE resource_type = 'material' AND del_flag = '1'")
    long countRatings();

    Map<String, Object> aggregateStatistics();

    @Select("SELECT id FROM recommendation_batch WHERE user_id = #{userId} AND status = 'ACTIVE' LIMIT 1")
    String findActiveBatchId(@Param("userId") Long userId);
}
