<template>
  <div class="recommendation-management">
    <div class="page-header">
      <h1 class="page-title">推荐管理</h1>
      <p class="page-desc">行为采集、时间衰减推荐与可复现的离线评估</p>
    </div>

    <el-row :gutter="20">
      <el-col :xs="24" :lg="8">
        <el-card shadow="never">
          <div slot="header" class="card-header">运行参数</div>
          <el-descriptions :column="1" border size="small">
            <el-descriptions-item label="推荐算法">用户协同过滤 + 热门补位</el-descriptions-item>
            <el-descriptions-item label="每次推荐数量">{{ config.topK }}</el-descriptions-item>
            <el-descriptions-item label="最小交互阈值">{{ config.minInteraction }}</el-descriptions-item>
            <el-descriptions-item label="时间衰减半衰期">{{ config.halfLifeDays }} 天</el-descriptions-item>
            <el-descriptions-item label="行为去重窗口">{{ metrics.deduplicationWindowMinutes || 5 }} 分钟</el-descriptions-item>
            <el-descriptions-item label="冷启动">{{ config.coldStartEnabled ? '启用热门推荐' : '关闭，返回空列表' }}</el-descriptions-item>
          </el-descriptions>
          <p class="form-tip">参数由服务端配置及环境变量统一管理，修改后重启生效。</p>
          <el-button type="primary" icon="el-icon-refresh" :loading="regenerating" @click="regenerateRecommendations">
            重新计算全部推荐
          </el-button>
        </el-card>

        <el-card shadow="never" class="section-card">
          <div slot="header" class="card-header">真实数据规模</div>
          <el-empty v-if="statistics.itemCount === 0" description="暂无已审核资料" :image-size="70" />
          <template v-else>
            <div class="info-row"><span>注册用户</span><strong>{{ number(statistics.userCount) }}</strong></div>
            <div class="info-row"><span>可推荐资料</span><strong>{{ number(statistics.itemCount) }}</strong></div>
            <div class="info-row"><span>原始行为事件</span><strong>{{ number(statistics.behaviorCount) }}</strong></div>
            <div class="info-row"><span>去重用户-资料对</span><strong>{{ number(statistics.interactionCount) }}</strong></div>
            <div class="info-row"><span>评分数量</span><strong>{{ number(statistics.ratingCount) }}</strong></div>
            <div class="density">交互密度 {{ formatPercent(statistics.density) }}</div>
            <el-progress :percentage="Math.min(100, statistics.density)" :show-text="false" />
            <p class="form-tip">用户数来自学生表；密度按用户与资料的去重交互对计算，不含默认值。</p>
          </template>
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="16">
        <el-card shadow="never">
          <div slot="header" class="card-header evaluation-header">
            <span>离线评估：协同过滤 vs 热门推荐</span>
            <el-button size="small" icon="el-icon-refresh" :loading="evaluating" @click="loadMetrics">重新评估</el-button>
          </div>
          <el-alert type="info" :closable="false" show-icon>
            <template slot="title">
              按行为时间全局排序，前 80% 训练，后 20% 测试；两种模型使用相同测试用户，测试行为不参与训练。
            </template>
          </el-alert>
          <el-empty v-if="!metrics.available" :description="metrics.emptyReason || '暂无可评估的行为数据'" />
          <template v-else>
            <el-row :gutter="12" class="dataset-summary">
              <el-col :xs="12" :sm="6"><div class="summary-label">评估 K</div><strong>{{ metrics.k }}</strong></el-col>
              <el-col :xs="12" :sm="6"><div class="summary-label">测试用户</div><strong>{{ metrics.evaluatedUsers }}</strong></el-col>
              <el-col :xs="12" :sm="6"><div class="summary-label">训练 / 测试行为</div><strong>{{ metrics.trainingInteractions }} / {{ metrics.testInteractions }}</strong></el-col>
              <el-col :xs="12" :sm="6"><div class="summary-label">时间切分点</div><strong class="cutoff">{{ formatTime(metrics.cutoff) }}</strong></el-col>
            </el-row>
            <el-table :data="comparison" border class="comparison-table">
              <el-table-column prop="name" label="模型" min-width="160" />
              <el-table-column label="Precision@K" min-width="125">
                <template slot-scope="scope">{{ metric(scope.row.precision) }}</template>
              </el-table-column>
              <el-table-column label="Recall@K" min-width="115">
                <template slot-scope="scope">{{ metric(scope.row.recall) }}</template>
              </el-table-column>
              <el-table-column label="HitRate@K" min-width="115">
                <template slot-scope="scope">{{ metric(scope.row.hitRate) }}</template>
              </el-table-column>
              <el-table-column label="NDCG@K" min-width="115">
                <template slot-scope="scope">{{ metric(scope.row.ndcg) }}</template>
              </el-table-column>
              <el-table-column label="目录覆盖率" min-width="115">
                <template slot-scope="scope">{{ metric(scope.row.catalogCoverage) }}</template>
              </el-table-column>
              <el-table-column label="计算耗时（ms/用户）" min-width="145">
                <template slot-scope="scope">{{ latency(scope.row.averageRecommendationTimeMsPerUser) }}</template>
              </el-table-column>
            </el-table>
            <p class="form-tip">Precision 分母固定为 K；HitRate 表示至少命中一次的用户占比；NDCG 考虑命中位置。目录覆盖率为推荐资源去重数 / 目录资源数；耗时只统计本机内存中的单用户推荐计算，不含数据库与网络，不等于生产接口延迟。</p>
          </template>
          <el-alert v-if="metrics.coldStartUsers || metrics.insufficientCandidateUsers" type="warning" :closable="false" class="boundary-alert">
            <template slot="title">
              {{ metrics.coldStartUsers || 0 }} 个无训练行为的新用户不参与离线效果计算，线上走热门补位；
              {{ metrics.insufficientCandidateUsers || 0 }} 个用户候选少于 K，按实际数量评估，不填充虚构结果。
            </template>
          </el-alert>
        </el-card>

        <el-card shadow="never" class="section-card">
          <div slot="header" class="card-header">闭环与安全边界</div>
          <el-steps :active="3" align-center finish-status="success">
            <el-step title="行为采集" description="同用户、资料、行为 5 分钟内去重" />
            <el-step title="推荐生成" description="SQL 聚合、时间衰减、批量写入" />
            <el-step title="离线评估" description="时间切分与热门基线对比" />
          </el-steps>
          <p class="form-tip">单用户发布使用独立事务：完整写入新批次后切换，失败回滚新批次，不清空旧推荐。</p>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script>
export default {
  name: 'RecommendationManagement',
  data() {
    return {
      regenerating: false,
      evaluating: false,
      config: { topK: 0, minInteraction: 0, halfLifeDays: 0, coldStartEnabled: false },
      statistics: { userCount: 0, itemCount: 0, behaviorCount: 0, ratingCount: 0, interactionCount: 0, density: 0 },
      metrics: { available: false, emptyReason: '正在读取真实评估数据' }
    }
  },
  computed: {
    comparison() {
      if (!this.metrics.available) return []
      return [
        { name: '协同过滤 + 热门补位', ...this.metrics.collaborative },
        { name: '热门推荐（基线）', ...this.metrics.popular }
      ]
    }
  },
  mounted() {
    this.loadConfig()
    this.loadStatistics()
    this.loadMetrics()
  },
  methods: {
    async loadConfig() {
      try {
        const { data } = await this.$http.get('/recommendation/getConfig')
        if (data.code === 0) this.config = data.data
      } catch (error) {
        this.$message.error('推荐配置读取失败')
      }
    },
    async loadStatistics() {
      try {
        const { data } = await this.$http.get('/recommendation/statistics')
        if (data.code === 0) this.statistics = data.data
      } catch (error) {
        this.$message.error('推荐统计读取失败')
      }
    },
    async loadMetrics() {
      this.evaluating = true
      try {
        const { data } = await this.$http.get('/recommendation/metrics')
        if (data.code === 0) this.metrics = data.data
      } catch (error) {
        this.metrics = { available: false, emptyReason: '评估失败，请检查数据库升级和服务日志后重试' }
      } finally {
        this.evaluating = false
      }
    },
    async regenerateRecommendations() {
      this.regenerating = true
      try {
        const { data } = await this.$http.post('/recommendation/regenerateAll')
        if (data.code === 0 && data.data.userCount > 0) {
          this.$message.success(`已为 ${data.data.userCount} 个用户发布推荐`)
        } else if (data.code === 0) {
          this.$message.warning('没有可发布的新推荐，旧结果保持不变')
        } else {
          this.$message.error(data.msg || '推荐生成失败，旧结果保持不变')
        }
      } catch (error) {
        this.$message.error('推荐生成失败，未发布失败用户的批次')
      } finally {
        this.regenerating = false
      }
    },
    number(value) { return Number(value || 0).toLocaleString() },
    metric(value) { return Number(value || 0).toFixed(4) },
    latency(value) { return Number(value || 0).toFixed(2) },
    formatPercent(value) { return `${Number(value || 0).toFixed(2)}%` },
    formatTime(value) { return value ? new Date(value).toLocaleString() : '暂无' }
  }
}
</script>

<style scoped>
.recommendation-management { padding: 16px; background: #f5f7fa; min-height: calc(100vh - 60px); }
.page-header { margin-bottom: 20px; }
.page-title { font-size: 24px; color: #1f2d3d; margin: 0 0 8px; }
.page-desc, .form-tip { font-size: 13px; line-height: 1.7; color: #909399; }
.card-header { font-size: 16px; font-weight: 600; color: #1f2d3d; }
.section-card { margin-top: 20px; }
.info-row { display: flex; justify-content: space-between; padding: 10px 0; border-bottom: 1px solid #ebeef5; color: #606266; }
.density { margin: 18px 0 8px; font-size: 14px; color: #606266; }
.evaluation-header { display: flex; align-items: center; justify-content: space-between; }
.dataset-summary { margin: 20px 0; text-align: center; }
.dataset-summary strong { display: block; margin-top: 8px; color: #303133; }
.dataset-summary .cutoff { font-size: 13px; }
.summary-label { color: #909399; font-size: 13px; }
.comparison-table { width: 100%; }
.boundary-alert { margin-top: 16px; }
@media (max-width: 1200px) { .section-card { margin-top: 20px; } }
</style>
