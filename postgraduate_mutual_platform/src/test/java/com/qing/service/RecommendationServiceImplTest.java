package com.qing.service;

import com.qing.config.RecommendationProperties;
import com.qing.dao.RecommendationDao;
import com.qing.dao.UserBehaviorDao;
import com.qing.entity.MaterialEntity;
import com.qing.entity.RecommendationEntity;
import com.qing.service.impl.RecommendationServiceImpl;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RecommendationServiceImplTest {

    @Test
    void normalizesDisplayedMatchPercentRelativeToBatchMaxAndKeepsRawScore() {
        RecommendationDao dao = mock(RecommendationDao.class);
        UserBehaviorDao behaviorDao = mock(UserBehaviorDao.class);
        RecommendationResultStore store = mock(RecommendationResultStore.class);
        RecommendationServiceImpl service = new RecommendationServiceImpl(
                dao, behaviorDao, store, mock(RecommendationProperties.class));

        RecommendationEntity first = entity(1L, 11L, 2.1D, "collaborative");
        RecommendationEntity second = entity(2L, 12L, 1.05D, "collaborative");
        RecommendationEntity fallback = entity(3L, 13L, 0.7D, "popular");
        when(dao.getUserRecommendations(org.mockito.ArgumentMatchers.eq(10L),
                org.mockito.ArgumentMatchers.anyInt())).thenReturn(Arrays.asList(first, second, fallback));

        MaterialEntity m1 = material(11L, "演示线性代数整理", "数学资料");
        MaterialEntity m2 = material(12L, "演示计算机网络整理", "计算机资料");
        MaterialEntity m3 = material(13L, "演示文学理论提纲", "综合备考");
        when(dao.findMaterialsByIds(Arrays.asList(11L, 12L, 13L))).thenReturn(Arrays.asList(m1, m2, m3));

        List<Map<String, Object>> result = service.getMaterialRecommendations(10L, 10, false);

        assertThat(result).hasSize(3);
        assertThat(result.get(0).get("matchPercent")).isEqualTo(100);
        assertThat(result.get(1).get("matchPercent")).isEqualTo(50);
        assertThat(result.get(2).get("matchPercent")).isEqualTo(33);
        assertThat(result.get(0).get("score")).isEqualTo(2.1D);
        assertThat(result.get(2).get("recommendType")).isEqualTo("popular");
        assertThat(result).extracting(item -> (String) item.get("picture")).doesNotHaveDuplicates();
    }

    private RecommendationEntity entity(Long id, Long resourceId, double score, String type) {
        RecommendationEntity entity = new RecommendationEntity();
        entity.setId(id);
        entity.setResourceId(resourceId);
        entity.setScore(score);
        entity.setRecommendType(type);
        return entity;
    }

    private MaterialEntity material(Long id, String title, String category) {
        MaterialEntity material = new MaterialEntity();
        material.setId(id);
        material.setTitle(title);
        material.setCategoryName(category);
        return material;
    }
}
