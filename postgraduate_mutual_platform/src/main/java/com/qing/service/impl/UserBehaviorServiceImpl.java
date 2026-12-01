package com.qing.service.impl;

import com.baomidou.mybatisplus.service.impl.ServiceImpl;
import com.qing.dao.UserBehaviorDao;
import com.qing.entity.UserBehaviorEntity;
import com.qing.service.UserBehaviorService;
import com.qing.domain.recommendation.BehaviorWeight;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Date;
import java.util.Locale;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 用户行为服务实现
 */
@Service("userBehaviorService")
@Slf4j
public class UserBehaviorServiceImpl extends ServiceImpl<UserBehaviorDao, UserBehaviorEntity> implements UserBehaviorService {
    private static final long DEDUPLICATION_WINDOW_MILLIS = 5 * 60 * 1000L;
    private final AtomicLong idSequence = new AtomicLong(System.currentTimeMillis() * 1000);
    private final SecureRandom nonce = new SecureRandom();
    
    @Autowired
    private UserBehaviorDao userBehaviorDao;
    
    @Override
    public void recordBehavior(UserBehaviorEntity behavior) {
        if (behavior.getUserId() == null || behavior.getResourceId() == null
                || behavior.getResourceType() == null || behavior.getBehaviorType() == null) {
            return;
        }
        behavior.setBehaviorType(behavior.getBehaviorType().toLowerCase(Locale.ROOT));
        behavior.setBehaviorTime(new Date());
        setBehaviorWeight(behavior);
        if ("material".equals(behavior.getResourceType())) {
            long bucket = behavior.getBehaviorTime().getTime() / DEDUPLICATION_WINDOW_MILLIS;
            try {
                behavior.setEventKey(eventKey(behavior, bucket));
                if (userBehaviorDao.countEventKey(behavior) > 0
                        || userBehaviorDao.countRecentDuplicate(behavior, new Date(behavior.getBehaviorTime().getTime()
                        - DEDUPLICATION_WINDOW_MILLIS)) > 0) {
                    return;
                }
            } catch (RuntimeException exception) {
                if (!missingColumn(exception)) {
                    throw exception;
                }
                log.warn("Behavior deduplication requires database/schema_recommendation.sql");
                behavior.setEventKey(null);
            }
        }
        if (behavior.getId() == null) {
            behavior.setId(idSequence.incrementAndGet());
        }
        if (behavior.getDelFlag() == null) {
            behavior.setDelFlag("1");
        }
        if (behavior.getEventKey() == null) {
            userBehaviorDao.insertWithoutDeduplication(behavior);
        } else {
            if (behavior.getId() == null) {
                behavior.setId(System.currentTimeMillis() * 1000 + nonce.nextInt(1000));
            }
            try {
                userBehaviorDao.insertDeduplicated(behavior);
            } catch (DuplicateKeyException exception) {
                log.debug("Ignoring duplicate behavior event {}", behavior.getEventKey());
            }
        }
    }
    
    private void setBehaviorWeight(UserBehaviorEntity behavior) {
        behavior.setWeight(BehaviorWeight.baseWeight(behavior.getBehaviorType()));
    }

    private String eventKey(UserBehaviorEntity behavior, long bucket) {
        String source = behavior.getUserId() + ":" + behavior.getResourceId() + ":"
                + behavior.getResourceType() + ":" + behavior.getBehaviorType() + ":" + bucket;
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(source.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder();
            for (int index = 0; index < 16; index++) {
                result.append(String.format("%02x", hash[index]));
            }
            return result.toString();
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }

    private boolean missingColumn(RuntimeException exception) {
        Throwable current = exception;
        while (current != null) {
            String message = current.getMessage();
            if (message != null && message.contains("Unknown column") && message.contains("event_key")) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
    
    @Override
    public List<UserBehaviorEntity> getUserResourceBehavior(Map<String, Object> params) {
        return userBehaviorDao.getUserResourceBehavior(params);
    }
    
    @Override
    public List<UserBehaviorEntity> getUserBehaviors(Long userId) {
        return userBehaviorDao.getUserBehaviors(userId);
    }
    
    @Override
    public List<UserBehaviorEntity> getResourceBehaviors(Long resourceId, String resourceType) {
        return userBehaviorDao.getResourceBehaviors(resourceId, resourceType);
    }
}
