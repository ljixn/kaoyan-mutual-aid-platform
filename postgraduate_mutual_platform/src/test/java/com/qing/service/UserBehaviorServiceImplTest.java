package com.qing.service;

import com.qing.dao.UserBehaviorDao;
import com.qing.entity.UserBehaviorEntity;
import com.qing.service.impl.UserBehaviorServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class UserBehaviorServiceImplTest {
    private UserBehaviorDao dao;
    private UserBehaviorServiceImpl service;

    @BeforeEach
    void setUp() {
        dao = mock(UserBehaviorDao.class);
        service = new UserBehaviorServiceImpl();
        ReflectionTestUtils.setField(service, "userBehaviorDao", dao);
    }

    @Test
    void deduplicatesRepeatedViewInsideFiveMinuteWindow() {
        when(dao.countEventKey(any())).thenReturn(1);
        service.recordBehavior(behavior());
        verify(dao, never()).insertDeduplicated(any());
    }

    @Test
    void storesCanonicalWeightAndDeduplicationKey() {
        UserBehaviorEntity behavior = behavior();
        when(dao.insertDeduplicated(any())).thenReturn(1);
        service.recordBehavior(behavior);
        assertEquals(0.5D, behavior.getWeight());
        assertNotNull(behavior.getEventKey());
        verify(dao).insertDeduplicated(behavior);
    }

    @Test
    void ignoresAnonymousEvents() {
        UserBehaviorEntity behavior = behavior();
        behavior.setUserId(null);
        service.recordBehavior(behavior);
        verify(dao, never()).insertDeduplicated(any());
    }

    @Test
    void oldSchemaStillAcceptsBehaviorsWithoutDeduplicationColumn() {
        UserBehaviorEntity behavior = behavior();
        when(dao.countEventKey(any())).thenThrow(new RuntimeException("Unknown column 'event_key'"));
        service.recordBehavior(behavior);
        assertEquals(null, behavior.getEventKey());
        verify(dao, never()).insertDeduplicated(any());
        verify(dao).insertWithoutDeduplication(behavior);
    }

    private UserBehaviorEntity behavior() {
        UserBehaviorEntity behavior = new UserBehaviorEntity();
        behavior.setUserId(1L);
        behavior.setResourceId(2L);
        behavior.setResourceType("material");
        behavior.setBehaviorType("view");
        return behavior;
    }
}
