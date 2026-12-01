import { createCrudOptions, crudParams, selectedIds } from './crudCore'

export { createCrudOptions, crudParams, selectedIds }

export default function createCrudMixin(options) {
  const config = createCrudOptions(options)
  const searchFields = config.searchFields || []

  return {
    components: config.formComponent ? { AddOrUpdate: config.formComponent } : {},
    data() {
      return {
        crudResource: config.resource,
        crudPermission: config.permission,
        searchForm: {},
        dataList: [],
        pageIndex: 1,
        pageSize: 10,
        totalPage: 0,
        dataListLoading: false,
        dataListSelections: [],
        showFlag: true,
        addOrUpdateFlag: false,
        categoryCrossAddOrUpdateFlag: false,
        layouts: 'total, sizes, prev, pager, next, jumper'
      }
    },
    methods: {
      search() {
        this.pageIndex = 1
        return this.getDataList()
      },
      getDataList() {
        const resource = this.crudResource
        const params = crudParams(this.pageIndex, this.pageSize, this.searchForm, searchFields)
        this.dataListLoading = true
        return this.$http({
          url: `${resource}/page`, method: 'get', params, silentError: true
        }).then(({ data }) => {
          if (data && data.code === 0) {
            this.dataList = data.data.list || []
            this.totalPage = data.data.total || 0
          } else {
            this.dataList = []
            this.totalPage = 0
            this.$message.error(data.msg || '列表加载失败')
          }
        }).catch(() => {
          this.dataList = []
          this.totalPage = 0
          this.$message.error('列表加载失败，请检查网络或重新登录')
        }).finally(() => {
          this.dataListLoading = false
        })
      },
      sizeChangeHandle(value) {
        this.pageSize = value
        this.pageIndex = 1
        this.getDataList()
      },
      currentChangeHandle(value) {
        this.pageIndex = value
        this.getDataList()
      },
      selectionChangeHandler(value) {
        this.dataListSelections = value
      },
      addOrUpdateHandler(id, type) {
        this.showFlag = false
        this.addOrUpdateFlag = true
        this.$nextTick(() => {
          this.$refs.addOrUpdate.init(id, type === 'info' ? 'info' : 'else')
        })
      },
      deleteHandler(id) {
        const resource = this.crudResource
        const ids = selectedIds(id, this.dataListSelections)
        if (!ids.length) return Promise.resolve()
        return this.$confirm(`确定进行[${id ? '删除' : '批量删除'}]操作?`, '提示', {
          confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning'
        }).then(() => this.$http({
          url: `${resource}/delete`, method: 'post', data: ids, silentError: true
        })).then(({ data }) => {
          if (data && data.code === 0) {
            this.$message.success('操作成功')
            if (this.dataList.length === ids.length && this.pageIndex > 1) this.pageIndex--
            return this.getDataList()
          }
          this.$message.error(data.msg || '删除失败')
        }).catch(error => {
          if (error !== 'cancel' && error !== 'close') this.$message.error('删除失败，请稍后重试')
        })
      }
    }
  }
}
