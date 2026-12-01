<template>
  <div class="main-content crud-page">
    <div v-show="showFlag">
      <el-form :inline="true" :model="searchForm" class="form-content" @submit.native.prevent>
        <el-form-item v-for="field in searchFields" :key="field.prop" :label="field.label">
          <el-input
            v-model="searchForm[field.prop]"
            :placeholder="field.placeholder || field.label"
            clearable
            @keyup.enter.native="search"
            @clear="search"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="success" icon="el-icon-search" :loading="dataListLoading" @click="search">查询</el-button>
        </el-form-item>
        <el-form-item v-if="isAuth(crudPermission, '新增')">
          <el-button type="primary" icon="el-icon-plus" @click="addOrUpdateHandler()">新增</el-button>
        </el-form-item>
        <el-form-item v-if="isAuth(crudPermission, '删除')">
          <el-button
            type="danger"
            icon="el-icon-delete"
            :disabled="!dataListSelections.length || dataListLoading"
            @click="deleteHandler()"
          >批量删除</el-button>
        </el-form-item>
      </el-form>

      <el-alert
        v-if="!isAuth(crudPermission, '查看')"
        title="当前账号没有查看权限，请联系管理员"
        type="warning"
        :closable="false"
        show-icon
      />
      <template v-else>
        <el-table
          v-loading="dataListLoading"
          :data="dataList"
          border
          stripe
          row-key="id"
          @selection-change="selectionChangeHandler"
        >
          <el-table-column type="selection" width="50" align="center" />
          <el-table-column type="index" label="序号" width="60" align="center" />
          <el-table-column
            v-for="column in columns"
            :key="column.prop"
            :prop="column.prop"
            :label="column.label"
            :width="column.width"
            :min-width="column.minWidth || 120"
            align="center"
            show-overflow-tooltip
          >
            <template slot-scope="scope">
              <slot :name="column.prop" :row="scope.row">{{ scope.row[column.prop] || '-' }}</slot>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="240" align="center" fixed="right">
            <template slot-scope="scope">
              <el-button type="success" size="mini" @click="addOrUpdateHandler(scope.row.id, 'info')">详情</el-button>
              <el-button v-if="isAuth(crudPermission, '修改')" type="primary" size="mini" @click="addOrUpdateHandler(scope.row.id)">修改</el-button>
              <el-button v-if="isAuth(crudPermission, '删除')" type="danger" size="mini" @click="deleteHandler(scope.row.id)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <el-pagination
          class="pagination-content"
          :layout="layouts"
          :current-page="pageIndex"
          :page-sizes="[10, 20, 50, 100]"
          :page-size="pageSize"
          :total="totalPage"
          background
          @size-change="sizeChangeHandle"
          @current-change="currentChangeHandle"
        />
      </template>
    </div>
    <component
      :is="formComponent"
      v-if="addOrUpdateFlag"
      ref="addOrUpdate"
      :parent="this"
    />
  </div>
</template>

<script>
import createCrudMixin from '@/mixins/crud'

export default {
  name: 'CrudPage',
  mixins: [createCrudMixin({ resource: 'config', permission: 'config' })],
  props: {
    resource: { type: String, required: true },
    permission: { type: String, required: true },
    columns: { type: Array, required: true },
    searchFields: { type: Array, default: () => [] },
    formComponent: { type: [Object, Function], required: true }
  },
  data() {
    return {
      configCrossAddOrUpdateFlag: false
    }
  },
  created() {
    this.crudResource = this.resource
    this.crudPermission = this.permission
    this.searchFields.forEach(field => this.$set(this.searchForm, field.prop, ''))
    if (this.isAuth(this.crudPermission, '查看')) this.search()
  },
  methods: {
    contentStyleChange() {}
  }
}
</script>

<style lang="scss" scoped>
.form-content {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 0;
  margin-bottom: 16px;
}
.pagination-content {
  margin-top: 16px;
  text-align: right;
}
.crud-page .el-button + .el-button {
  margin-left: 8px;
}
</style>
