package com.qing.service.impl;

import com.baomidou.mybatisplus.service.impl.ServiceImpl;
import com.qing.dao.UserRatingDao;
import com.qing.entity.UserRatingEntity;
import com.qing.service.UserRatingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

/**
 * 用户评分服务实现
 */
@Service("userRatingService")
public class UserRatingServiceImpl extends ServiceImpl<UserRatingDao, UserRatingEntity> implements UserRatingService {
    
    @Autowired
    private UserRatingDao userRatingDao;
    
    @Override
    public void submitRating(UserRatingEntity rating) {
        // 检查是否已经评分
        UserRatingEntity existingRating = userRatingDao.getUserResourceRating(
            rating.getUserId(), rating.getResourceId(), rating.getResourceType()
        );
        
        if (existingRating != null) {
            // 更新评分
            existingRating.setRating(rating.getRating());
            existingRating.setComment(rating.getComment());
            existingRating.setRatingTime(new Date());
            this.updateById(existingRating);
        } else {
            // 新增评分
            rating.setId(new Date().getTime() + new Double(Math.floor(Math.random() * 1000)).longValue());
            if (rating.getDelFlag() == null) {
                rating.setDelFlag("1");
            }
            rating.setRatingTime(new Date());
            this.insert(rating);
        }
    }
    
    @Override
    public List<UserRatingEntity> getUserRatings(Long userId) {
        return userRatingDao.getUserRatings(userId);
    }
    
    @Override
    public List<UserRatingEntity> getResourceRatings(Long resourceId, String resourceType) {
        return userRatingDao.getResourceRatings(resourceId, resourceType);
    }
    
    @Override
    public UserRatingEntity getUserResourceRating(Long userId, Long resourceId, String resourceType) {
        return userRatingDao.getUserResourceRating(userId, resourceId, resourceType);
    }
}
