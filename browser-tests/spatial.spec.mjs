import { test, expect } from '@playwright/test'

test('3D bundle loads on demand, with a catalog image fallback without WebGL2', async ({ page }) => {
  await page.addInitScript(() => {
    const original = HTMLCanvasElement.prototype.getContext
    HTMLCanvasElement.prototype.getContext = function(type, ...args) {
      if (type === 'webgl2' || type === 'webgl') return null
      return original.call(this, type, ...args)
    }
  })
  const chunks = []
  page.on('request', request => { if (request.url().includes('Product3DViewer-')) chunks.push(request.url()) })
  await page.goto('/engineering')
  await expect(page.getByRole('heading', {name: 'Engineering lab'})).toBeVisible()
  expect(chunks).toHaveLength(0)
  await page.getByRole('button', {name: 'Try 3D'}).click()
  await expect(page.getByText('Interactive 3D is unavailable in this browser. Showing the catalog image instead.')).toBeVisible()
  await expect(page.locator('.three-fallback img')).toBeVisible()
  expect(chunks.length).toBeGreaterThan(0)
  await page.getByRole('button', {name: 'Hide 3D'}).click()
  await expect(page.locator('.three-fallback img')).toHaveCount(0)
})

test('engineering panel offers a real peer connection code', async ({ page }) => {
  await page.goto('/engineering')
  await page.getByRole('button', {name: 'Share with another browser'}).click()
  await page.getByRole('button', {name: 'Create offer'}).click()
  await expect(page.getByLabel('Connection code to share privately')).toBeVisible({timeout: 15000})
  const signal = JSON.parse(await page.getByLabel('Connection code to share privately').inputValue())
  expect(signal.type).toBe('offer')
  expect(signal.sdp).toContain('m=application')
})
