<template>
  <crud-page
    resource="commoditycategory"
    permission="commoditycategory"
    :columns="columns"
    :search-fields="searchFields"
    :form-component="formComponent"
  />
</template>

<script>
import CrudPage from '@/components/common/CrudPage'
import AddOrUpdate from './add-or-update'

export default {
  components: { CrudPage },
  data() {
    return {
      formComponent: AddOrUpdate,
      searchFields: [
        { prop: 'categoryName', label: '分类名' },
        { prop: 'description', label: '描述' }
      ],
      columns: [
        { prop: 'categoryName', label: '分类名' },
        { prop: 'description', label: '描述', minWidth: 180 },
        { prop: 'createdTime', label: '创建时间', minWidth: 160 },
        { prop: 'status', label: '状态', width: 100 }
      ]
    }
  }
}
</script>
