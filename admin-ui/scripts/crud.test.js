const assert = require('node:assert/strict')
const fs = require('node:fs')
const path = require('node:path')
const { createCrudOptions, crudParams, selectedIds } = require('../src/mixins/crudCore')

assert.throws(() => createCrudOptions({ resource: 'config' }), /permission/)
assert.deepEqual(crudParams(2, 20, { name: '  数学  ', empty: '' }, ['name', 'empty']), {
  page: 2, limit: 20, sort: 'id', name: '%数学%'
})
assert.deepEqual(selectedIds(null, [{ id: '1' }, { id: 3 }]), [1, 3])
assert.deepEqual(selectedIds(7, []), [7])

const routerPath = path.resolve(__dirname, '../src/router/index.js')
const source = fs.readFileSync(routerPath, 'utf8')
const start = source.indexOf('export function routePermission')
const end = source.indexOf('\n}', start) + 2
const routePermission = new Function(`${source.slice(start, end).replace('export ', '')}; return routePermission`)()
assert.equal(routePermission('/orders/已支付'), 'orders/已支付')
assert.equal(routePermission('/commoditycategory'), null)

console.log('CRUD parameter, deletion and route-permission tests passed.')
