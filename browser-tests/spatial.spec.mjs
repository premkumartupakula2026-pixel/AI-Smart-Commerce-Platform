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


test('product previews retain the selected SKU photograph, support tilt and do not substitute generic geometry', async ({ page }) => {
  const first = '11111111-1111-4111-8111-111111111111'
  const second = '22222222-2222-4222-8222-222222222222'
  const rows = {
    [first]: { id: first, slug: 'test-laptop', name: 'Catalog Laptop A', brand: 'Test', categoryName: 'Electronics', categoryId: first,
      productType: 'Laptops', price: 1000, rating: 4, stock: 2, sku: 'TEST-A', reviewCount: 0, description: 'Test item', shortDescription: 'Test laptop', imageUrl: '/catalog-fixtures/laptop.svg' },
    [second]: { id: second, slug: 'test-laptop-b', name: 'Catalog Laptop B', brand: 'Test', categoryName: 'Electronics', categoryId: second,
      productType: 'Laptops', price: 1200, rating: 4, stock: 1, sku: 'TEST-B', reviewCount: 0, description: 'Test item', shortDescription: 'Other laptop', imageUrl: '/catalog-fixtures/laptop-b.svg' },
  }
  await page.addInitScript(() => {
    const original = HTMLCanvasElement.prototype.getContext
    HTMLCanvasElement.prototype.getContext = function(type, ...args) {
      if (type === 'webgl2' || type === 'webgl') return null
      return original.call(this, type, ...args)
    }
  })
  await page.route('**/catalog-fixtures/*.svg', route => route.fulfill({
    contentType: 'image/svg+xml',
    body: '<svg xmlns="http://www.w3.org/2000/svg" width="240" height="180"><rect width="240" height="180" fill="' + (route.request().url().includes('laptop-b') ? 'red' : 'blue') + '"/></svg>'
  }))
  page.on('pageerror', error => console.log('Browser error:', error.message))
  page.on('console', message => { if (message.type() === 'error') console.log('Browser console error:', message.text()) })
  await page.route('**/api/**', async route => {
    const path = new URL(route.request().url()).pathname
    const row = rows[path.split('/').at(-1)]
    await route.fulfill({ json: row || { products: [], content: [], items: [], itemCount: 0, total: 0, reviewCount: 0, averageRating: 0, reviews: [] },
      headers: { 'Access-Control-Allow-Origin': '*', 'Content-Type': 'application/json' } })
  })
  for (const row of Object.values(rows)) {
    await page.goto('/products/id/' + row.id)
    await expect(page.getByRole('heading', {name: row.name})).toBeVisible({timeout: 15000})
    const original = page.getByRole('img', {name: row.name + ' product image'})
    await expect(original).toHaveAttribute('src', row.imageUrl)
    await page.getByRole('button', {name: 'View in 3D', exact: true}).click()
    const stage = page.locator('.catalog-photo-stage')
    const photo = stage.getByRole('img', {name: row.name + ' catalog photograph'})
    await expect(photo).toHaveAttribute('src', row.imageUrl)
    await expect(photo).toBeVisible()
    await expect.poll(() => photo.evaluate(img => img.naturalWidth)).toBeGreaterThan(0)
    await expect(page.getByText('This is a photo preview, not a full 360° product model.', {exact: false})).toBeVisible()
    await page.getByRole('button', {name: 'Rotate photo right'}).click()
    await expect(stage).toHaveAttribute('data-yaw', '15')
    await page.getByRole('button', {name: 'Zoom in', exact: true}).click()
    await expect(stage).toHaveAttribute('data-zoom', '1.1')
    await page.getByRole('button', {name: 'Reset', exact: true}).click()
    await expect(stage).toHaveAttribute('data-yaw', '0')
    await page.getByRole('button', {name: 'View product image', exact: true}).click()
    await expect(original).toHaveAttribute('src', row.imageUrl)
  }
})


test('all 24 original catalog photos and GLBs are valid and match their product keys', async ({ request }) => {
  const { readFile } = await import('node:fs/promises')
  const manifest = JSON.parse(await readFile(new URL('../src/components/spatialCatalog.json', import.meta.url), 'utf8'))
  const backend = JSON.parse(await readFile(new URL('../backend/src/main/resources/spatial-catalog.json', import.meta.url), 'utf8'))
  const assemblies = JSON.parse(await readFile(new URL('../src/components/spatialParts.json', import.meta.url), 'utf8'))
  expect(Object.keys(assemblies)).toHaveLength(24)
  expect(manifest).toEqual(backend)
  expect(manifest).toHaveLength(24)
  expect(new Set(manifest.map(row => row.sku)).size).toBe(24)
  const categories = {}
  for (const row of manifest) {
    categories[row.category] = (categories[row.category] || 0) + 1
    expect(row.image).toBe('/catalog/' + row.key + '.jpg')
    expect(row.model).toBe('/models/' + row.key + '.glb')
    const photo = await request.get(row.image)
    expect(photo.ok()).toBeTruthy()
    expect((await photo.body()).subarray(0, 2).toString('hex')).toBe('ffd8')
    const model = await request.get(row.model)
    expect(model.ok()).toBeTruthy()
    const bytes = await model.body()
    expect(bytes.subarray(0, 4).toString()).toBe('glTF')
    expect(bytes.readUInt32LE(8)).toBe(bytes.length)
    const header = JSON.parse(bytes.subarray(20, 20 + bytes.readUInt32LE(12)).toString())
    expect(header.meshes.length).toBeGreaterThan(0)
    const assembly = assemblies[row.model]
    expect(assembly.parts.length).toBeGreaterThanOrEqual(3)
    const assigned = assembly.parts.flatMap(part => part.nodes)
    expect(new Set(assigned).size).toBe(assigned.length)
    expect(assigned.sort()).toEqual(header.scenes[header.scene ?? 0].nodes.map(i => header.nodes[i].name).sort())
    expect(header.materials.map(material => material.name)).toContain(assembly.finishMaterial)
    expect(assembly.parts.some(part => part.offset.some(n => n !== 0))).toBeTruthy()
    // New images must be 560 × 560 studio renders, not the previous 420px previews.
    const image = await photo.body()
    let size
    let i = 2
    while (i < image.length - 8) {
      if (image[i] !== 0xff) break
      const marker = image[i+1]
      if (marker === 0xc0 || marker === 0xc2) {
        size = [image.readUInt16BE(i+7), image.readUInt16BE(i+5)]
        break
      }
      i += 2 + image.readUInt16BE(i+2)
    }
    expect(size).toEqual([560,560])
  }
  expect(Object.keys(categories)).toHaveLength(12)
  expect(Object.values(categories).every(count => count === 2)).toBeTruthy()
})

for (const batch of [0, 1, 2]) {
  test(`studio batch ${batch + 1}: every product loads its real component groups and matching image`, async ({ page }) => {
    test.setTimeout(150000)
    const { readFile } = await import('node:fs/promises')
    const manifest = JSON.parse(await readFile(new URL('../src/components/spatialCatalog.json', import.meta.url), 'utf8'))
    const assemblies = JSON.parse(await readFile(new URL('../src/components/spatialParts.json', import.meta.url), 'utf8'))
    const selected = manifest.slice(batch * 8, batch * 8 + 8)
    const ids = selected.map((_, i) => '11111111-1111-4111-8111-' + String(batch * 8 + i + 1).padStart(12,'0'))
    const models = []
    page.on('request', request => { if (request.url().endsWith('.glb')) models.push(new URL(request.url()).pathname) })
    await page.route('**/api/**', async route => {
      const i = ids.indexOf(new URL(route.request().url()).pathname.split('/').at(-1))
      const row = selected[i]
      await route.fulfill({ json: row ? {id:ids[i],slug:'spatial-'+row.key,name:row.name,brand:'ShopSense Studio',categoryName:row.category,categoryId:ids[0],productType:row.productType,price:row.price,rating:0,stock:30,sku:row.sku,reviewCount:0,description:row.description,shortDescription:row.description,imageUrl:row.image} : {products:[],content:[],items:[],itemCount:0,total:0,reviewCount:0,averageRating:0,reviews:[]}, headers:{'Access-Control-Allow-Origin':'*','Content-Type':'application/json'} })
    })
    for (let i = 0; i < selected.length; i++) {
      const row = selected[i]
      await page.goto('/products/id/' + ids[i])
      await expect(page.getByRole('heading',{name:row.name})).toBeVisible()
      const photo = page.getByRole('img',{name:row.name+' product image'})
      await expect(photo).toHaveAttribute('src',row.image)
      await expect.poll(() => photo.evaluate(img => img.naturalWidth)).toBe(560)
      await page.getByRole('button',{name:'View in 3D'}).click()
      await expect(page.locator('.three-canvas canvas')).toBeVisible({timeout:20000})
      const meter = page.getByRole('progressbar', {name:'Component separation'})
      await expect(meter).toHaveAttribute('data-part-count', String(assemblies[row.model].parts.length), {timeout:20000})
      await expect.poll(() => models.includes(row.model)).toBeTruthy()
      await expect(page.getByText('SKU-matched 3D asset.',{exact:false})).toBeVisible()
      await page.getByRole('button',{name:'Pause rotation'}).click()
      if (i === 0) {
        const progress = () => meter.evaluate(element => element.value)
        await page.getByRole('button',{name:'Explode',exact:true}).click()
        await expect.poll(progress,{timeout:15000}).toBe(100)
        await page.getByRole('button',{name:'Sage finish'}).click()
        await expect(page.getByRole('button',{name:'Sage finish'})).toHaveAttribute('aria-pressed','true')
        await page.getByRole('button',{name:'Assemble',exact:true}).click()
        await expect.poll(progress,{timeout:15000}).toBe(0)
        await page.getByRole('button',{name:'Play animation'}).click()
        await expect.poll(progress,{timeout:15000}).toBeGreaterThan(10)
        await page.getByRole('button',{name:'Pause animation'}).click()
        await expect(page.getByRole('button',{name:'Resume animation'})).toBeVisible()
        await page.waitForTimeout(250)
        const frozen = await progress()
        await page.waitForTimeout(350)
        expect(await progress()).toBe(frozen)
        await page.getByRole('button',{name:'Resume animation'}).click()
        await expect(page.getByRole('button',{name:'Pause animation'})).toBeVisible()
        await page.getByRole('button',{name:'Reset studio'}).click()
        await expect(meter).toHaveAttribute('data-part-count', String(assemblies[row.model].parts.length), {timeout:20000})
        await expect.poll(progress).toBe(0)
        await expect(page.getByRole('button',{name:'Original finish'})).toHaveAttribute('aria-pressed','true')
      }
      await page.getByRole('button',{name:'View product image'}).click()
      await expect(photo).toHaveAttribute('src',row.image)
    }
    expect([...new Set(models)]).toEqual(selected.map(row => row.model))
  })
}
