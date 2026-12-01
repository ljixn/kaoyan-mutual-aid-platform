<template>
  <crud-page
    resource="config"
    permission="config"
    :columns="columns"
    :search-fields="searchFields"
    :form-component="formComponent"
  >
    <template #value="{ row }">
      <el-image
        v-if="row.value"
        :src="row.value.split(',')[0]"
        :preview-src-list="row.value.split(',')"
        fit="cover"
        style="width: 120px; height: 68px"
      />
      <span v-else>无图片</span>
    </template>
  </crud-page>
</template>

<script>
import CrudPage from '@/components/common/CrudPage'
import AddOrUpdate from './add-or-update'

export default {
  components: { CrudPage },
  data() {
    return {
      formComponent: AddOrUpdate,
      searchFields: [{ prop: 'name', label: '名称' }],
      columns: [
        { prop: 'name', label: '名称' },
        { prop: 'value', label: '轮播图', minWidth: 180 }
      ]
    }
  }
}
</script>
