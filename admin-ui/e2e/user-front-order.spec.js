const { test, expect } = require('@playwright/test')

const frontBase = (process.env.FRONT_E2E_BASE_URL || 'http://localhost:8080/postgraduate').replace(/\/$/, '')
const apiBase = frontBase + '/'

async function loginByApi(request, role, account) {
  const response = await request.post(apiBase + role + '/login', {
    data: { account, password: 'DemoPass123!' }
  })
  expect(response.status()).toBe(200)
  const body = await response.json()
  expect(body.code).toBe(0)
  return body.token
}

async function loginStudentThroughPage(page) {
  await page.goto(frontBase + '/front/pages/login/login.html')
  await page.waitForFunction(() => window.layui && window.layui.form)
  await page.locator('input[name="account"]').fill('demo_student')
  await page.locator('input[name="password"]').fill('DemoPass123!')
  await page.locator('input[name="role"][value="student"]').evaluate(el => { el.checked = true })
  const loginResponse = page.waitForResponse(response =>
    response.request().method() === 'POST' && response.url().endsWith('/student/login')
  )
  await page.locator('button.btn-submit').first().click()
  const response = await loginResponse
  expect(response.status()).toBe(200)
  await page.waitForURL('**/front/index.html', { timeout: 15000 })
  const token = await page.evaluate(() => localStorage.getItem('Token'))
  expect(token).toBeTruthy()
  return token
}

test('student buys through the user UI and repeated idempotency key charges once', async ({ page, request }) => {
  const token = await loginStudentThroughPage(page)
  const beforeSessionResponse = await request.get(apiBase + 'student/session', { headers: { Token: token } })
  const beforeMoney = Number((await beforeSessionResponse.json()).data.money)
  const beforeProductResponse = await request.get(apiBase + 'commodity/detail/90010')
  const beforeProduct = (await beforeProductResponse.json()).data

  const detailResponse = page.waitForResponse(response =>
    response.url().includes('/commodity/detail/90010') && response.status() === 200
  )
  await page.goto(frontBase + '/front/pages/commodity/detail.html?id=90010')
  await detailResponse
  await expect(page.locator('#app')).toContainText('演示数学复习全书')
  await page.getByRole('button', { name: /立即购买/ }).click()

  await page.waitForURL('**/orders/confirm.html')
  await expect(page.locator('input[name="address"]:checked')).toHaveCount(1)
  await expect(page.locator('#app')).toContainText('演示数学复习全书')

  const checkoutRequestPromise = page.waitForRequest(req =>
    req.method() === 'POST' && req.url().endsWith('/orders/checkout')
  )
  const checkoutResponsePromise = page.waitForResponse(res => res.url().endsWith('/orders/checkout'))
  await page.getByRole('button', { name: /模拟支付并下单/ }).click()

  const checkoutRequest = await checkoutRequestPromise
  const checkoutPayload = checkoutRequest.postDataJSON()
  const checkoutResponse = await checkoutResponsePromise
  expect(checkoutResponse.status()).toBe(200)
  const firstOrder = (await checkoutResponse.json()).data
  expect(firstOrder.status).toBe('已支付')

  await page.waitForURL('**/orders/list.html', { timeout: 15000 })
  await expect(page.locator('tbody')).toContainText('演示数学复习全书')
  expect(await page.evaluate(() => localStorage.getItem('orderGoods'))).toBeNull()
  expect(await page.evaluate(() => localStorage.getItem('orderIdempotency'))).toBeNull()

  const afterFirstSession = await (await request.get(apiBase + 'student/session', { headers: { Token: token } })).json()
  const afterFirstProduct = await (await request.get(apiBase + 'commodity/detail/90010')).json()
  expect(Number(afterFirstSession.data.money)).toBeCloseTo(beforeMoney - Number(beforeProduct.price), 2)
  expect(afterFirstProduct.data.stock).toBe(beforeProduct.stock - 1)

  const repeatResponse = await request.post(apiBase + 'orders/checkout', {
    headers: { Token: token },
    data: checkoutPayload
  })
  expect(repeatResponse.status()).toBe(200)
  const repeatOrder = (await repeatResponse.json()).data
  expect(String(repeatOrder.id)).toBe(String(firstOrder.id))

  const afterRepeatSession = await (await request.get(apiBase + 'student/session', { headers: { Token: token } })).json()
  const afterRepeatProduct = await (await request.get(apiBase + 'commodity/detail/90010')).json()
  expect(Number(afterRepeatSession.data.money)).toBeCloseTo(Number(afterFirstSession.data.money), 2)
  expect(afterRepeatProduct.data.stock).toBe(afterFirstProduct.data.stock)

  const publicStatusWithExpiredToken = await page.evaluate(url =>
    window.fetch(url, { headers: { Token: 'expired-or-unknown-token' } }).then(res => res.status), apiBase + 'commodity/list')
  expect(publicStatusWithExpiredToken).toBe(200)
})

test('logout from the user frontend revokes the server token', async ({ page, request }) => {
  const token = await loginStudentThroughPage(page)
  await page.goto(frontBase + '/front/index.html')
  const logoutLink = page.locator('ul li a').filter({ hasText: '退出' })
  await expect(logoutLink).toBeVisible()

  const logoutResponsePromise = page.waitForResponse(response =>
    response.request().method() === 'POST' && response.url().endsWith('/student/logout')
  )
  await logoutLink.click()
  const logoutResponse = await logoutResponsePromise
  expect(logoutResponse.status()).toBe(200)
  await page.waitForURL('**/front/pages/login/login.html', { timeout: 10000 })
  expect(await page.evaluate(() => localStorage.getItem('Token'))).toBeNull()

  const oldSession = await request.get(apiBase + 'student/session', { headers: { Token: token } })
  expect(oldSession.status()).toBe(401)
})

test('another student cannot read orders and cart checkout selects only one item', async ({ page, request }) => {
  const studentToken = await loginByApi(request, 'student', 'demo_student')
  const peerToken = await loginByApi(request, 'student', 'demo_peer')

  const addressBody = await (await request.get(apiBase + 'address/list', { headers: { Token: studentToken } })).json()
  const addressId = addressBody.data.list[0].id
  const createResponse = await request.post(apiBase + 'orders/checkout', {
    headers: { Token: studentToken },
    data: {
      tableName: 'material',
      goodId: 90011,
      quantity: 1,
      addressId,
      idempotencyKey: 'e2e-peer-check-' + Date.now()
    }
  })
  expect(createResponse.status()).toBe(200)
  const studentOrderId = (await createResponse.json()).data.id

  const forbiddenDetail = await request.get(apiBase + 'orders/detail/' + studentOrderId, {
    headers: { Token: peerToken }
  })
  expect(forbiddenDetail.status()).toBe(403)

  const peerOrders = await (await request.get(apiBase + 'orders/list', {
    headers: { Token: peerToken },
    params: { page: 1, limit: 50 }
  })).json()
  expect(peerOrders.data.list.every(item => String(item.id) !== String(studentOrderId))).toBeTruthy()

  const savedCartIds = []
  for (const item of [{ tableName: 'commodity', goodId: 90010 }, { tableName: 'material', goodId: 90011 }]) {
    const saveResponse = await request.post(apiBase + 'cart/save', {
      headers: { Token: peerToken },
      data: { tableName: item.tableName, goodId: item.goodId, quantity: 1 }
    })
    expect(saveResponse.status()).toBe(200)
  }
  const cartBody = await (await request.get(apiBase + 'cart/list', {
    headers: { Token: peerToken },
    params: { page: 1, limit: 50 }
  })).json()
  const addedItems = cartBody.data.list.slice(0, 2)
  addedItems.forEach(item => savedCartIds.push(item.id))

  await page.goto(frontBase + '/front/pages/login/login.html')
  await page.evaluate(tokenValue => {
    localStorage.setItem('Token', tokenValue)
    localStorage.setItem('userTable', 'student')
    localStorage.setItem('sessionTable', 'student')
    localStorage.setItem('role', 'student')
  }, peerToken)
  await page.goto(frontBase + '/front/pages/cart/list.html')
  await page.waitForFunction(() => document.querySelectorAll('input[name="cartItem"]').length >= 2)
  await page.locator('input[name="cartItem"]').nth(1).check()
  await page.getByRole('button', { name: /点击购买/ }).click()
  await page.waitForURL('**/orders/confirm.html')
  const selectedGoods = await page.evaluate(() => JSON.parse(localStorage.getItem('orderGoods')))
  expect(selectedGoods).toHaveLength(1)
  expect(String(selectedGoods[0].goodId)).toBe(String(addedItems[1].goodId))

  if (savedCartIds.length > 0) {
    await request.post(apiBase + 'cart/delete', { headers: { Token: peerToken }, data: savedCartIds })
  }
})
