package com.qing.integration;

import com.qing.service.RecommendationService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.ContextConfiguration;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ContextConfiguration(initializers = MySqlTestDatabase.Initializer.class)
@ExtendWith(MySqlTestDatabase.AvailableCondition.class)
class DemoSeedIT {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private RecommendationService recommendationService;

    @BeforeEach
    void setUp() {
        seedDemoData();
    }

    @AfterEach
    void removeDemoFixtures() {
        jdbc.update("DELETE FROM recommendation WHERE user_id IN (90002,90003,90020,90021,90022,90023,90024,90025)");
        jdbc.update("DELETE FROM recommendation_batch WHERE user_id IN (90002,90003,90020,90021,90022,90023,90024,90025)");
        jdbc.update("DELETE FROM user_behavior WHERE id = 90014 OR id BETWEEN 91001 AND 91080");
        jdbc.update("DELETE FROM material WHERE id = 90011 OR id BETWEEN 90101 AND 90119");
        jdbc.update("DELETE FROM student WHERE id IN (90002,90003,90020,90021,90022,90023,90024,90025)");
    }

    @Test
    void publishesUnseenMaterialDetailsWithCollaborativeCandidatesForDemoStudent() {
        assertDemoCounts();
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM user_behavior behavior "
                + "LEFT JOIN student student ON student.id = behavior.user_id "
                + "LEFT JOIN material material ON material.id = behavior.resource_id "
                + "WHERE (behavior.id = 90014 OR behavior.id BETWEEN 91001 AND 91080) "
                + "AND (student.id IS NULL OR material.id IS NULL OR material.status <> '通过')", Integer.class));
        Set<Long> seen = new HashSet<>(jdbc.queryForList("SELECT DISTINCT resource_id FROM user_behavior "
                + "WHERE user_id = 90002 AND resource_type = 'material'", Long.class));

        List<Map<String, Object>> recommendations = recommendationService.getMaterialRecommendations(90002L, 10, true);

        assertEquals(10, recommendations.size());
        assertEquals(10L, recommendations.stream().map(item -> item.get("resourceId")).distinct().count());
        assertTrue(recommendations.stream().noneMatch(item -> seen.contains((Long) item.get("resourceId"))));
        assertTrue(recommendations.stream().allMatch(item -> item.get("title") != null));
        assertTrue(recommendations.stream().anyMatch(item -> "collaborative".equals(item.get("recommendType"))));
        assertEquals(10, jdbc.queryForObject("SELECT COUNT(*) FROM recommendation recommendation "
                + "INNER JOIN recommendation_batch batch ON batch.id = recommendation.batch_id "
                + "WHERE batch.user_id = 90002 AND batch.status = 'ACTIVE'", Integer.class));
    }

    @Test
    void evaluatesChronologicalHoldoutWithEnoughUsersAndCandidates() {
        Map<String, Object> report = recommendationService.offlineMetrics();

        assertTrue((Boolean) report.get("available"));
        assertEquals("global-time-80-20", report.get("splitStrategy"));
        assertEquals(10, report.get("k"));
        assertNotNull(report.get("cutoff"));
        assertEquals(64, report.get("trainingInteractions"));
        assertEquals(17, report.get("testInteractions"));
        assertEquals(8, report.get("evaluatedUsers"));
        assertEquals(0, report.get("coldStartUsers"));
        assertEquals(0, report.get("insufficientCandidateUsers"));
        assertNull(report.get("emptyReason"));
        for (String algorithm : Arrays.asList("collaborative", "popular")) {
            Map<?, ?> metrics = (Map<?, ?>) report.get(algorithm);
            for (String metric : Arrays.asList("precision", "recall", "hitRate", "ndcg")) {
                double value = ((Number) metrics.get(metric)).doubleValue();
                assertTrue(Double.isFinite(value) && value >= 0D && value <= 1D);
            }
        }
    }

    @Test
    void replayDoesNotDuplicateSignalsOrOverwriteEditedDemoRecords() {
        jdbc.update("UPDATE user_behavior SET behavior_time = DATE_SUB(behavior_time, INTERVAL 1 DAY), duration = 75 "
                + "WHERE id = 91001");
        Map<String, Object> originalBehavior = jdbc.queryForMap("SELECT behavior_time, duration, weight, event_key "
                + "FROM user_behavior WHERE id = 91001");
        jdbc.update("UPDATE student SET password = 'edited-password-hash', money = 7.50 WHERE id = 90002");
        jdbc.update("UPDATE material SET title = '保留自定义提纲', stock = 2, status = '已下架', del_flag = '0' "
                + "WHERE id = 90011");

        seedDemoData();

        assertDemoCounts();
        assertEquals("edited-password-hash", jdbc.queryForObject("SELECT password FROM student WHERE id = 90002", String.class));
        assertEquals(0, new BigDecimal("7.50").compareTo(jdbc.queryForObject("SELECT money FROM student WHERE id = 90002", BigDecimal.class)));
        assertEquals("保留自定义提纲", jdbc.queryForObject("SELECT title FROM material WHERE id = 90011", String.class));
        assertEquals(2, jdbc.queryForObject("SELECT stock FROM material WHERE id = 90011", Integer.class));
        assertEquals("已下架", jdbc.queryForObject("SELECT status FROM material WHERE id = 90011", String.class));
        assertEquals("0", jdbc.queryForObject("SELECT del_flag FROM material WHERE id = 90011", String.class));
        assertEquals(originalBehavior, jdbc.queryForMap("SELECT behavior_time, duration, weight, event_key "
                + "FROM user_behavior WHERE id = 91001"));
    }

    private void assertDemoCounts() {
        assertEquals(8, jdbc.queryForObject("SELECT COUNT(*) FROM student "
                + "WHERE id IN (90002,90003,90020,90021,90022,90023,90024,90025)", Integer.class));
        assertEquals(20, jdbc.queryForObject("SELECT COUNT(*) FROM material WHERE id = 90011 OR id BETWEEN 90101 AND 90119", Integer.class));
        assertEquals(81, jdbc.queryForObject("SELECT COUNT(*) FROM user_behavior WHERE id = 90014 OR id BETWEEN 91001 AND 91080", Integer.class));
    }

    private void seedDemoData() {
        jdbc.execute((ConnectionCallback<Void>) connection -> {
            ScriptUtils.executeSqlScript(connection, new ClassPathResource("db/seed/R__demo_data.sql"));
            return null;
        });
    }
}
