// Read-only browser export checks. Requires the app, Chrome, existing playwright-core and Python openpyxl.
import assert from 'node:assert/strict'
import { execFileSync } from 'node:child_process'
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import { chromium } from 'playwright-core'
import { signIn } from './session.mjs'

const WEB = process.env.ERP_WEB_URL || 'http://localhost:5173'
const PYTHON = process.env.ERP_PYTHON || 'python3'
execFileSync(PYTHON, ['-c', 'import openpyxl']) // Fail before opening Chrome if the independent reader is unavailable.
const OUT = fileURLToPath(new URL('./artifacts/excel/', import.meta.url))
mkdirSync(OUT, { recursive: true })
const manifest = []
const browser = await chromium.launch({ channel: 'chrome' })
const page = await browser.newPage({ viewport: { width: 1366, height: 850 }, acceptDownloads: true })
page.setDefaultTimeout(10000)
const errors = []
page.on('pageerror', error => errors.push(error.message))
await signIn(page, WEB)

async function records(route, q) {
  const all = []
  for (let pageNumber = 0; ; pageNumber++) {
    const response = await page.request.get(`${WEB}/api/${route}?q=${encodeURIComponent(q)}&page=${pageNumber}&size=100`)
    assert.equal(response.status(), 200)
    const data = await response.json()
    all.push(...data.content)
    if (pageNumber + 1 >= data.totalPages) break
  }
  if (route === 'items') {
    return Promise.all(all.map(async row => (await page.request.get(`${WEB}/api/items/${row.id}`)).json()))
  }
  return all
}

async function download(route, q, file) {
  const expected = await records(route, q)
  await page.goto(`${WEB}/${route}?q=${encodeURIComponent(q)}&page=1`)
  await page.getByRole('heading', { name: /Master$/, exact: false }).waitFor()
  const button = page.getByRole('button', { name: 'Export Excel', exact: true })
  const add = page.getByRole('link', { name: /^\+ Add / })
  const [buttonBox, addBox] = await Promise.all([button.boundingBox(), add.boundingBox()])
  assert.ok(Math.abs(buttonBox.y - addBox.y) < 2, 'Export and Add must sit beside each other')
  const pending = page.waitForEvent('download')
  await button.click()
  const result = await pending
  assert.match(result.suggestedFilename(), /-master\.xlsx$/)
  await result.saveAs(OUT + file)
  assert.equal(readFileSync(OUT + file).subarray(0, 2).toString(), 'PK')
  await page.getByRole('status').filter({ hasText: 'Excel download started.' }).waitFor()
  assert.equal(await button.isEnabled(), true)
  manifest.push({ route, file, records: expected })
}

try {
  for (const route of ['items', 'customers', 'suppliers']) {
    // The same search shown in the list must be sent to the export endpoint, including punctuation.
    const all = await records(route, '')
    const field = route === 'items' ? 'itemCode' : route === 'customers' ? 'custCode' : 'suppCode'
    const q = all[0]?.[field] || ''
    await download(route, '', `${route}-all.xlsx`)
    await download(route, q, `${route}-filtered.xlsx`)
    await download(route, 'no-such-record-%_&+日本語', `${route}-empty.xlsx`)
    console.log(`PASS ${route}: all records, current search, empty export, download and success feedback`)
  }

  await page.goto(`${WEB}/items?q=bolt%26nut&page=2`)
  let release
  const gate = new Promise(resolve => { release = resolve })
  let requests = 0
  await page.route('**/api/items/export?*', async route => {
    requests++
    assert.equal(new URL(route.request().url()).searchParams.get('q'), 'bolt&nut')
    assert.equal(new URL(route.request().url()).searchParams.has('page'), false)
    await gate
    await route.fulfill({ status: 503, contentType: 'application/problem+json', body: JSON.stringify({ detail: 'Export temporarily unavailable. Please try again.' }) })
  })
  await page.getByRole('button', { name: 'Export Excel', exact: true }).click()
  const busy = page.getByRole('button', { name: 'Exporting…', exact: true })
  await busy.waitFor()
  assert.equal(await busy.isDisabled(), true)
  await page.getByRole('status').filter({ hasText: 'Preparing all matching records' }).waitFor()
  release()
  await page.getByRole('alert').filter({ hasText: 'Export temporarily unavailable' }).waitFor()
  assert.equal(requests, 1)
  assert.equal(await page.getByRole('button', { name: 'Export Excel', exact: true }).isEnabled(), true)
  await page.screenshot({ path: OUT + 'error-desktop.png', fullPage: true })
  await page.unroute('**/api/items/export?*')

  await page.route('**/api/items/export?*', route => route.abort('failed'))
  await page.getByRole('button', { name: 'Export Excel', exact: true }).click()
  await page.getByRole('alert').filter({ hasText: 'Cannot reach the server' }).waitFor()
  await page.unroute('**/api/items/export?*')
  console.log('PASS loading, disabled button, one request, server errors and network errors')
  await download('items', '', 'items-retry.xlsx')
  assert.equal(await page.getByRole('alert').count(), 0)
  console.log('PASS retry clears the error and successfully downloads Excel')

  await page.setViewportSize({ width: 375, height: 812 })
  await page.emulateMedia({ reducedMotion: 'reduce' })
  await page.goto(`${WEB}/customers`)
  await page.getByRole('button', { name: 'Export Excel', exact: true }).waitFor()
  const button = await page.getByRole('button', { name: 'Export Excel', exact: true }).boundingBox()
  const add = await page.getByRole('link', { name: '+ Add Customer', exact: true }).boundingBox()
  assert.ok(button.x >= 0 && add.x + add.width <= 375 && Math.abs(button.y - add.y) < 2)
  await page.screenshot({ path: OUT + 'mobile.png', fullPage: true })
  await page.setViewportSize({ width: 812, height: 375 })
  await page.screenshot({ path: OUT + 'landscape.png', fullPage: true })
  await page.setViewportSize({ width: 1366, height: 850 })
  await page.goto(`${WEB}/items`)
  await page.getByRole('button', { name: 'Export Excel', exact: true }).waitFor()
  await page.screenshot({ path: OUT + 'desktop.png', fullPage: true })
  assert.deepEqual(errors, [])
  writeFileSync(OUT + 'manifest.json', JSON.stringify(manifest, null, 2))
  execFileSync(PYTHON, [fileURLToPath(new URL('../scripts/verify-excel-exports.py', import.meta.url)), OUT + 'manifest.json'], { stdio: 'inherit' })
  console.log('PASS mobile and desktop layout; no browser exceptions; independent workbook verification')
} finally {
  await browser.close()
}
