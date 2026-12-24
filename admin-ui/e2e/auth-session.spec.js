const { test, expect } = require('@playwright/test')

const apiBase = process.env.E2E_API_BASE || 'http://localhost:8080/postgraduate/'

test('student login and logout revoke the server token', async ({ page, request }) => {
  await page.goto('/login')
  await expect(page.locator('.login-form')).toBeVisible()

  await page.locator('input[name="account"]').fill('demo_student')
  await page.locator('input[name="password"]').fill('DemoPass123!')
  await page.locator('input[name="code"]').fill(
    (await page.locator('.getCodeBt span').allTextContents()).join('').trim()
  )
  await page.locator('.role .el-radio').filter({ hasText: '考生' }).click()
  await page.locator('.loginInBt').click()

  await expect(page).toHaveURL(/\/index\/$/)
  await expect(page.getByText('退出登录', { exact: true })).toBeVisible()
  const token = await page.evaluate(() => JSON.parse(localStorage.getItem('Token')))
  expect(token).toBeTruthy()

  const logoutResponsePromise = page.waitForResponse(response =>
    response.request().method() === 'POST' && response.url().endsWith('/student/logout')
  )
  await page.getByText('退出登录', { exact: true }).click()
  const logoutResponse = await logoutResponsePromise

  expect(logoutResponse.status()).toBe(200)
  await expect(page).toHaveURL(/\/login$/)
  expect(await page.evaluate(() => localStorage.getItem('Token'))).toBeNull()

  const oldSession = await request.get(apiBase + 'student/session', {
    headers: { Token: token }
  })
  expect(oldSession.status()).toBe(401)
})

test('anonymous users are redirected away from protected pages', async ({ page }) => {
  await page.goto('/index/')
  await expect(page.locator('.login-form')).toBeVisible()
  await expect(page).toHaveURL(/\/login\?redirect=/)
})
