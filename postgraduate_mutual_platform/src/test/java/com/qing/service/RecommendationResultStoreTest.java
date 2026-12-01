package com.qing.service;

import com.qing.dao.RecommendationDao;
import com.qing.entity.RecommendationEntity;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RecommendationResultStoreTest {
    private final RecommendationDao dao = mock(RecommendationDao.class);
    private final RecommendationResultStore store = new RecommendationResultStore(dao);

    @Test
    void publishesCompleteBatchBeforeRemovingOldResults() {
        RecommendationEntity recommendation = new RecommendationEntity();
        when(dao.findActiveBatchId(1L)).thenReturn("old-batch");
        store.publish(1L, "new-batch", Collections.singletonList(recommendation));

        org.mockito.InOrder order = inOrder(dao);
        order.verify(dao).findActiveBatchId(1L);
        order.verify(dao).insertBatch(Collections.singletonList(recommendation));
        order.verify(dao).createBatch("new-batch", 1L);
        order.verify(dao).replacePreviousBatch("new-batch", 1L);
        order.verify(dao).activateBatch("new-batch", 1);
        order.verify(dao).deleteInactiveUserRecommendations("new-batch", 1L);
    }

    @Test
    void keepsOldBatchWhenNewBatchInsertFails() {
        doThrow(new IllegalStateException("insert failed")).when(dao).insertBatch(org.mockito.ArgumentMatchers.anyList());
        assertThrows(IllegalStateException.class, () -> store.publish(1L, "failed-batch",
                Collections.singletonList(new RecommendationEntity())));
        verify(dao, never()).activateBatch(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyInt());
        verify(dao, never()).replacePreviousBatch(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyLong());
        verify(dao, never()).deleteInactiveUserRecommendations(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyLong());
    }

    @Test
    void publishesInAnIndependentRollbackTransaction() throws NoSuchMethodException {
        Transactional transactional = RecommendationResultStore.class
                .getMethod("publish", Long.class, String.class, java.util.List.class)
                .getAnnotation(Transactional.class);
        assertEquals(Propagation.REQUIRES_NEW, transactional.propagation());
    }
}
