export function createCrudOptions(options) {
  const required = ['resource', 'permission']
  required.forEach(key => {
    if (!options[key]) throw new Error(`CRUD 页面缺少 ${key} 配置`)
  })
  return options
}

export function crudParams(pageIndex, pageSize, searchForm, searchFields) {
  const params = { page: pageIndex, limit: pageSize, sort: 'id' }
  searchFields.forEach(field => {
    const value = searchForm[field]
    if (value !== '' && value !== undefined && value !== null) {
      params[field] = `%${String(value).trim()}%`
    }
  })
  return params
}

export function selectedIds(id, selections) {
  return id ? [Number(id)] : selections.map(item => Number(item.id))
}
