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

test('two browser tabs exchange a product UUID over a WebRTC data channel', async ({ page, context }) => {
  const other = await context.newPage()
  for (const tab of [page, other]) {
    await tab.goto('/engineering')
    await tab.getByRole('button', {name: 'Share with another browser'}).click()
  }
  await page.getByRole('button', {name: 'Create offer'}).click()
  const offerField = page.getByLabel('Connection code to share privately')
  await expect(offerField).toBeVisible({timeout: 15000})
  const offer = await offerField.inputValue()
  expect(JSON.parse(offer).sdp).toContain('m=application')
  await other.getByLabel('Received connection code').fill(offer)
  await other.getByRole('button', {name: 'Create answer'}).click()
  const answerField = other.getByLabel('Connection code to share privately')
  await expect(answerField).toBeVisible({timeout: 15000})
  await page.getByLabel('Received connection code').fill(await answerField.inputValue())
  await page.getByRole('button', {name: 'Apply answer'}).click()
  await expect(page.getByRole('button', {name: 'Send product'})).toBeDisabled()
  await page.getByLabel('Product UUID').fill('11111111-1111-4111-8111-111111111111')
  await expect(page.getByRole('button', {name: 'Send product'})).toBeEnabled({timeout: 15000})
  await page.getByRole('button', {name: 'Send product'}).click()
  await expect(other.getByRole('link', {name:'Open received product'})).toHaveAttribute('href','/products/id/11111111-1111-4111-8111-111111111111')
})
