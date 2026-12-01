package com.qing.dao;

import com.baomidou.mybatisplus.mapper.BaseMapper;
import com.qing.domain.recommendation.BehaviorEvent;
import com.qing.entity.UserBehaviorEntity;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 用户行为DAO
 */
public interface UserBehaviorDao extends BaseMapper<UserBehaviorEntity> {
    
    /**
     * 获取用户对特定资源的行为
     */
    List<UserBehaviorEntity> getUserResourceBehavior(@Param("params") Map<String, Object> params);
    
    /**
     * 获取用户的所有行为
     */
    List<UserBehaviorEntity> getUserBehaviors(@Param("userId") Long userId);
    
    /**
     * 获取资源的所有行为
     */
    List<UserBehaviorEntity> getResourceBehaviors(@Param("resourceId") Long resourceId, @Param("resourceType") String resourceType);

    List<BehaviorEvent> aggregateMaterialInteractions(@Param("before") java.util.Date before);

    @Select("SELECT COUNT(*) FROM user_behavior WHERE event_key = #{eventKey} AND del_flag = '1'")
    int countEventKey(UserBehaviorEntity behavior);

    @Select("SELECT COUNT(*) FROM (SELECT id FROM user_behavior WHERE user_id = #{behavior.userId} "
            + "AND resource_id = #{behavior.resourceId} AND resource_type = #{behavior.resourceType} "
            + "AND behavior_type = #{behavior.behaviorType} AND behavior_time &gt; #{since} "
            + "AND behavior_time &lt;= #{behavior.behaviorTime} AND del_flag = '1' LIMIT 1) duplicate_event")
    int countRecentDuplicate(@Param("behavior") UserBehaviorEntity behavior, @Param("since") java.util.Date since);

    @Insert("INSERT INTO user_behavior (id, user_id, resource_id, resource_type, behavior_type, "
            + "behavior_time, duration, weight, del_flag, event_key) VALUES (#{id}, #{userId}, #{resourceId}, "
            + "#{resourceType}, #{behaviorType}, #{behaviorTime}, #{duration}, #{weight}, #{delFlag}, #{eventKey})")
    int insertDeduplicated(UserBehaviorEntity behavior);

    @Insert("INSERT INTO user_behavior (id, user_id, resource_id, resource_type, behavior_type, "
            + "behavior_time, duration, weight, del_flag) VALUES (#{id}, #{userId}, #{resourceId}, "
            + "#{resourceType}, #{behaviorType}, #{behaviorTime}, #{duration}, #{weight}, #{delFlag})")
    int insertWithoutDeduplication(UserBehaviorEntity behavior);

    @Select("SELECT COUNT(DISTINCT user_id) FROM user_behavior WHERE resource_type = 'material' AND del_flag = '1'")
    long countActiveUsers();

    @Select("SELECT COUNT(*) FROM user_behavior WHERE resource_type = 'material' AND del_flag = '1'")
    long countBehaviorEvents();

    @Select("SELECT COUNT(DISTINCT CONCAT(user_id, ':', resource_id)) FROM user_behavior "
            + "WHERE resource_type = 'material' AND del_flag = '1'")
    long countDistinctInteractions();
}
