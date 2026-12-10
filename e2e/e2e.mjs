// Browser end-to-end tests. Needs both servers running and the demo data loaded; see ../README.md.
// Creates records prefixed E2E<digits> and removes them at the end. Run it only against a local database.
import { execFileSync } from 'node:child_process'
import { mkdirSync } from 'node:fs'
import { fileURLToPath } from 'node:url'
import { chromium } from 'playwright-core'
import { env, signIn } from './session.mjs'

const WEB = 'http://localhost:5173'
const RUN = 'E2E' + Date.now().toString().slice(-6)
const SHOTS = fileURLToPath(new URL('./artifacts', import.meta.url))
mkdirSync(SHOTS, { recursive: true })
const results = []
const consoleErrors = []

// Goes through the browser context, so it uses the same session as the page.
const api = async (path, method = 'GET', body) => {
  const token = (await page.context().cookies()).find((c) => c.name === 'XSRF-TOKEN')?.value
  const r = await page.request.fetch(`${WEB}/api${path}`, {
    method,
    headers: { ...(body && { 'Content-Type': 'application/json' }), ...(token && { 'X-XSRF-TOKEN': token }) },
    data: body && JSON.stringify(body),
  })
  return r.status() === 204 ? null : r.json()
}
const find = async (route, code) => (await api(`/${route}?q=${code}`)).content[0]

// Dropdown values have no delete API, so they are removed with the mysql client using backend/.env.
const mysql = (sql) => execFileSync('mysql',
  ['-h', '127.0.0.1', '-P', env.DB_PORT, '-u', env.DB_USERNAME, env.DB_NAME, '-e', sql],
  { env: { ...process.env, MYSQL_PWD: env.DB_PASSWORD } })

const browser = await chromium.launch({ channel: 'chrome' })
const page = await browser.newPage({ viewport: { width: 1366, height: 850 } })
page.setDefaultTimeout(6000)
let unloadPrompts = 0
page.on('dialog', (d) => { if (d.type() === 'beforeunload') unloadPrompts++; d.accept() })
const discard = () => page.getByRole('dialog', { name: 'Unsaved changes' }).getByRole('button', { name: 'Discard changes' }).click()
page.on('pageerror', (e) => consoleErrors.push(e.message))
page.on('console', (m) => {
  // Expected 4xx responses are logged by Chrome as "Failed to load resource".
  if (['error', 'warning'].includes(m.type()) && !m.text().startsWith('Failed to load resource')) consoleErrors.push(m.text())
})

await signIn(page, WEB)

// Fail before creating anything if a prerequisite is missing.
mysql('select 1')
if (!(await find('items', 'DEMO-ITEM-001'))) {
  console.error('Demo data is not loaded. Run: ./scripts/demo-data.sh load')
  await browser.close()
  process.exit(1)
}

const see = (text) => page.getByText(text, { exact: false }).first().waitFor()
const check = (cond, msg) => { if (!cond) throw new Error(msg) }
async function step(name, fn) {
  try {
    await fn()
    results.push(['PASS', name])
  } catch (e) {
    results.push(['FAIL', name, e.message.split('\n').slice(0, 3).join(' | ')])
    await page.screenshot({ path: `${SHOTS}/fail-${results.length}.png`, fullPage: true })
  }
}
const goto = (p) => page.goto(WEB + p)
const button = (name) => page.getByRole('button', { name, exact: true })
const link = (name) => page.getByRole('link', { name, exact: true })
const save = () => button('Save').click()
const row = (code) => page.getByRole('row').filter({ hasText: code })
const mapRows = () => page.getByRole('table', { name: 'Mappings' }).locator('tbody tr')
const codeSelect = () => page.locator('label:has-text("Select Code") select')
const nameSelect = () => page.locator('label:has-text("Select Name") select')
async function addMapping(type, id) {
  await page.getByLabel(`Is ${type}`).check()
  await codeSelect().locator(`option[value="${id}"]`).waitFor({ state: 'attached' })
  await codeSelect().selectOption(String(id))
  await button('Add').click()
}
async function confirmDelete(code) {
  await row(code).getByRole('button', { name: 'Delete' }).click()
  await page.getByRole('dialog').getByRole('button', { name: 'Delete' }).click()
}

const CUST = `${RUN}-C`, SUPP = `${RUN}-S`, ITEM = `${RUN}-I`
let custId, suppId

await step('Dashboard counts match the API', async () => {
  await goto('/')
  const s = await api('/dashboard/summary')
  for (const [label, key] of [['Total Items', 'items'], ['Total Customers', 'customers'], ['Total Suppliers', 'suppliers'],
    ['Customer Mappings', 'customerMappings'], ['Supplier Mappings', 'supplierMappings']]) {
    await page.locator(`[data-testid="${label}"]`).filter({ hasText: new RegExp(`^${s[key]}$`) }).waitFor()
  }
  await page.screenshot({ path: `${SHOTS}/dashboard.png` })
})

await step('Dashboard quick action opens the new item form', async () => {
  await link('+ New Item').click()
  await see('New Item')
})

await step('Customer: required-field messages', async () => {
  await goto('/customers/new')
  await save()
  await see('Customer Code is required.')
  await see('Customer Name is required.')
})

await step('Customer: create with state lookup and inline-added city', async () => {
  await page.locator('#custCode').fill(CUST)
  await page.locator('#custName').fill('E2E Customer')
  await page.locator('#countryId').selectOption({ label: 'India' })
  await page.locator('#stateId').selectOption({ label: 'Maharashtra' })
  await button('Add City').click()
  await page.getByLabel('New City').fill(`${RUN}-City`)
  await page.getByLabel('New City').press('Enter')
  await page.locator('#cityId option:checked').filter({ hasText: `${RUN}-City` }).waitFor({ state: 'attached' })
  await save()
  await see(`Customer ${CUST} saved.`)
  const c = await find('customers', CUST)
  check(c.city === `${RUN}-City` && c.state === 'Maharashtra' && c.country === 'India', 'lookup text not stored')
  custId = c.id
})

await step('Customer: edit persists after refresh and keeps lookups', async () => {
  await row(CUST).getByRole('link', { name: 'Edit' }).click()
  await page.locator('#contactPerson').fill('Edited Contact')
  await save()
  await see(`Customer ${CUST} saved.`)
  await goto(`/customers/${custId}`)
  await page.reload()
  check(await page.locator('#contactPerson').inputValue() === 'Edited Contact', 'edit lost')
  await page.locator('#stateId option:checked').filter({ hasText: 'Maharashtra' }).waitFor({ state: 'attached' })
  check(await page.locator('#custName').isDisabled(), 'view mode is editable')
})

await step('Customer: duplicate code shows the backend message', async () => {
  await goto('/customers/new')
  await page.locator('#custCode').fill(CUST.toLowerCase())
  await page.locator('#custName').fill('Dup')
  await save()
  await see('already exists')
})

await step('Supplier: digit validation, create, edit, persisted after refresh', async () => {
  await goto('/suppliers/new')
  await page.locator('#suppCode').fill(SUPP)
  await page.locator('#suppName').fill('E2E Supplier')
  await page.locator('#mobile').fill('12ab')
  await save()
  await see('Digits only, up to 10.')
  // Typed key by key, so a browser length limit would show up as a cut value.
  await page.locator('#mobile').clear()
  await page.locator('#mobile').pressSequentially('919876543210')
  check(await page.locator('#mobile').inputValue() === '919876543210', 'long mobile was cut')
  await save()
  await see('Digits only, up to 10.')
  check(!(await find('suppliers', SUPP)), 'over-length mobile was saved')
  await page.locator('#mobile').fill('0987654321')
  await save()
  await see(`Supplier ${SUPP} saved.`)
  suppId = (await find('suppliers', SUPP)).id
  await goto(`/suppliers/${suppId}/edit`)
  await page.locator('#suppName').fill('E2E Supplier Edited')
  await save()
  await see(`Supplier ${SUPP} saved.`)
  await page.reload()
  await see('E2E Supplier Edited')
})

await step('Mapping: code and name dropdowns stay in sync', async () => {
  await goto('/items/new')
  await page.getByLabel('Is Customer').check()
  await codeSelect().locator(`option[value="${custId}"]`).waitFor({ state: 'attached' })
  await codeSelect().selectOption(String(custId))
  check(await nameSelect().inputValue() === String(custId), 'name did not follow code')
  await nameSelect().selectOption('')
  check(await codeSelect().inputValue() === '', 'code did not follow name')
})

await step('Mapping: add both types, block duplicate, remove, nothing saved yet', async () => {
  await page.locator('#itemCode').fill(ITEM)
  await page.locator('#itemName').fill('E2E Item')
  await page.locator('#unitId').selectOption({ label: 'Nos' })
  await addMapping('Customer', custId)
  await addMapping('Supplier', suppId)
  check(await mapRows().count() === 2, 'expected two rows')
  await addMapping('Supplier', suppId)
  await see('is already in the list')
  check(await mapRows().count() === 2, 'duplicate row added')
  await button(`Delete ${CUST}`).click()
  check(await mapRows().count() === 1, 'row not removed')
  await addMapping('Customer', custId)
  check(!(await find('items', ITEM)), 'item persisted before Save')
  await page.screenshot({ path: `${SHOTS}/item-form.png`, fullPage: true })
})

await step('Mapping: Save refuses a partner that is selected but not added; Enter adds it', async () => {
  await button(`Delete ${SUPP}`).click()
  await page.getByLabel('Is Supplier').check()
  await codeSelect().selectOption(String(suppId))
  await save()
  await see('is selected but not added')
  check(!(await find('items', ITEM)), 'item saved without the selected supplier')
  await codeSelect().press('Enter')
  await mapRows().filter({ hasText: SUPP }).waitFor()
  check(await mapRows().count() === 2, 'Enter did not add exactly one row')
  check(page.url().endsWith('/items/new') && !(await find('items', ITEM)), 'Enter submitted the form')
})

let itemId
await step('Item: create with both mappings, persisted after refresh', async () => {
  await save()
  await see(`Item ${ITEM} saved.`)
  itemId = (await find('items', ITEM)).id
  const d = await api(`/items/${itemId}`)
  check(d.customers[0]?.id === custId && d.suppliers[0]?.id === suppId && d.uom === 'Nos', 'mappings not stored')
  await goto(`/items/${itemId}`)
  await page.reload()
  await mapRows().filter({ hasText: CUST }).waitFor()
  await mapRows().filter({ hasText: SUPP }).waitFor()
})

await step('Customer and supplier views list mapped items; item delete states the mappings lost', async () => {
  const table = page.getByRole('table', { name: 'Mapped items' })
  for (const [route, id] of [['customers', custId], ['suppliers', suppId]]) {
    await goto(`/${route}/${id}`)
    await table.getByRole('row').filter({ hasText: ITEM }).getByRole('link', { name: 'View' }).click()
    await page.waitForURL(`**/items/${itemId}`)
  }
  await goto(`/items?q=${ITEM}`)
  await row(ITEM).getByRole('button', { name: 'Delete' }).click()
  await see('1 supplier(s), 1 customer(s)')
  await page.getByRole('dialog').getByRole('button', { name: 'Cancel' }).click()
})

await step('Item: saving over a newer version is refused and the other save survives', async () => {
  await goto(`/items/${itemId}/edit`)
  await page.locator('#material').fill('Stale edit')
  // Another user removes the supplier while this form is open.
  const supplierMapping = (await api(`/items/${itemId}`)).suppliers[0]
  await api(`/mappings/suppliers/${supplierMapping.mappingId}`, 'DELETE')
  await api('/mappings/suppliers', 'POST', { itemId, supplierId: suppId })
  await save()
  await see('Someone else changed this record')
  const d = await api(`/items/${itemId}`)
  check(d.material !== 'Stale edit' && d.suppliers.length === 1, 'stale save was applied')
  await link('Cancel').click()
  await discard()
})

await step('Item: edit loads existing mappings; Cancel discards changes', async () => {
  await goto(`/items/${itemId}/edit`)
  await mapRows().filter({ hasText: SUPP }).waitFor()
  check(await mapRows().count() === 2, 'existing mappings not loaded')
  await page.locator('#itemName').fill('SHOULD NOT SAVE')
  await button(`Delete ${SUPP}`).click()
  await link('Cancel').click()
  await discard()
  await row(ITEM).waitFor()
  const d = await api(`/items/${itemId}`)
  check(d.itemName === 'E2E Item' && d.suppliers.length === 1, 'cancel did not discard')
})

await step('Item: Clear restores the loaded values and mappings', async () => {
  await goto(`/items/${itemId}/edit`)
  await mapRows().filter({ hasText: SUPP }).waitFor()
  await page.locator('#itemName').fill('Changed')
  await button(`Delete ${SUPP}`).click()
  await button('Clear').click()
  check(await page.locator('#itemName').inputValue() === 'E2E Item' && await mapRows().count() === 2, 'not restored')
})

await step('Item: removing all mappings sends empty arrays and persists', async () => {
  await button(`Delete ${SUPP}`).click()
  await button(`Delete ${CUST}`).click()
  await page.locator('#itemName').fill('E2E Item Edited')
  const [request] = await Promise.all([page.waitForRequest((r) => r.method() === 'PUT'), save()])
  const body = request.postDataJSON()
  check(JSON.stringify([body.customerIds, body.supplierIds]) === '[[],[]]', 'arrays not sent empty')
  await see(`Item ${ITEM} saved.`)
  const d = await api(`/items/${itemId}`)
  check(d.itemName === 'E2E Item Edited' && !d.customers.length && !d.suppliers.length && d.uom === 'Nos', 'not persisted')
})

await step('Delete of mapped customer and supplier is refused with a message', async () => {
  await goto(`/items/${itemId}/edit`)
  await addMapping('Customer', custId)
  await addMapping('Supplier', suppId)
  await save()
  await see(`Item ${ITEM} saved.`)
  for (const [route, code] of [['customers', CUST], ['suppliers', SUPP]]) {
    await goto(`/${route}?q=${code}`)
    await confirmDelete(code)
    await see('is mapped to 1 item(s)')
    check(await find(route, code), 'record was deleted')
  }
})

await step('Delete: confirmation can be cancelled, then item, customer, supplier are deleted', async () => {
  await goto(`/items?q=${ITEM}`)
  await row(ITEM).getByRole('button', { name: 'Delete' }).click()
  await page.getByRole('dialog').getByRole('button', { name: 'Cancel' }).click()
  check(await find('items', ITEM), 'deleted despite cancel')
  for (const [route, code] of [['items', ITEM], ['customers', CUST], ['suppliers', SUPP]]) {
    await goto(`/${route}?q=${code}`)
    await confirmDelete(code)
    await see('No records match your search.')
    check(!(await find(route, code)), `${route} still exists`)
  }
})

await step('Search and pagination, state kept across refresh', async () => {
  for (let i = 10; i < 22; i++) await api('/customers', 'POST', { custCode: `${RUN}-P${i}`, custName: `Paged ${i}` })
  await goto('/customers')
  await page.getByLabel('Search').fill(`${RUN}-P`)
  await see('12 record(s)')
  await see('Page 1 of 2')
  await button('Next').click()
  await row(`${RUN}-P21`).waitFor()
  await page.reload()
  await see('Page 2 of 2')
  await confirmDelete(`${RUN}-P21`)
  await see('11 record(s)')
  await page.getByLabel('Search').fill(`${RUN}-P15`)
  await see('1 record(s)')
})

await step('No page-level horizontal scroll at 1024px', async () => {
  await page.setViewportSize({ width: 1024, height: 768 })
  for (const p of ['/', '/items', '/items/new', '/customers', '/suppliers/new']) {
    await goto(p)
    await page.waitForLoadState('networkidle')
    check(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth), `overflow on ${p}`)
  }
})


const unsaved = () => page.getByRole('dialog', { name: 'Unsaved changes' })
const side = (name) => page.getByRole('navigation', { name: 'Main' }).getByRole('link', { name })

await step('Unsaved changes: no prompt for an untouched or reverted form', async () => {
  await goto('/customers/new')
  await side('Supplier Master').click()
  await page.getByRole('button', { name: 'Next' }).waitFor()
  await goto('/customers/new')
  await page.locator('#custName').fill('temp')
  await page.locator('#custName').fill('')
  await side('Dashboard').click()
  await see('Quick Actions')
})

await step('Unsaved changes: sidebar, Back button and Cancel prompt; Keep editing keeps input', async () => {
  await goto('/')
  await link('+ New Customer').click()
  await page.locator('#custName').fill('unsaved')
  await side('Item Master').click()
  await unsaved().getByRole('button', { name: 'Keep editing' }).click()
  check(await page.locator('#custName').inputValue() === 'unsaved', 'input lost')
  await page.goBack()
  await unsaved().getByRole('button', { name: 'Keep editing' }).click()
  check(page.url().endsWith('/customers/new'), 'Back left the form')
  await link('Cancel').click()
  await discard()
  await page.waitForURL(/\/customers$/)
})

await step('Unsaved changes: refresh triggers the browser prompt', async () => {
  await goto('/suppliers/new')
  await page.locator('#suppName').click()
  await page.keyboard.type('unsaved')
  const before = unloadPrompts
  await page.reload()
  check(unloadPrompts === before + 1, 'no beforeunload prompt')
})

await step('Unsaved changes: a mapping-only change prompts', async () => {
  const demo = (await find('items', 'DEMO-ITEM-001')).id
  await goto(`/items/${demo}/edit`)
  await button('Delete DEMO-SUPP-001').click()
  await side('Dashboard').click()
  await discard()
  await see('Quick Actions')
  check((await api(`/items/${demo}`)).suppliers.length === 1, 'demo mapping changed')
})

const lookupForms = [
  ['items', 'itemCode', 'itemName', [['categoryId', 'Category'], ['subCategoryId', 'Sub Category'], ['manufacturerId', 'Manufacturer Name'],
    ['colourId', 'Colour'], ['unitId', 'Unit (UOM)'], ['userId', 'User'], ['branchId', 'Login Branch']]],
  ['customers', 'custCode', 'custName', [['customerTypeId', 'Customer Type'], ['consigneeId', 'Consignee'], ['countryId', 'Country'],
    ['stateId', 'State'], ['cityId', 'City'], ['branchId', 'Login Branch'], ['loginUserId', 'Login User']]],
  ['suppliers', 'suppCode', 'suppName', [['suppTypeId', 'Supplier Type'], ['countryId', 'Country'], ['stateId', 'State'],
    ['cityId', 'City'], ['branchId', 'Login Branch'], ['loginUserId', 'Login User']]],
]
for (const [route, codeId, nameId, lookups] of lookupForms) {
  await step(`Inline add: all ${lookups.length} "+" buttons on ${route}, values saved with the record`, async () => {
    await goto(`/${route}/new`)
    const code = `${RUN}-L-${route}`
    await page.locator(`#${codeId}`).fill(code)
    await page.locator(`#${nameId}`).fill('Lookup test')
    for (const [field, label] of lookups) {
      const value = `${RUN}-${route[0]}-${field}`
      await button(`Add ${label}`).click()
      await page.getByLabel(`New ${label}`, { exact: true }).fill(value)
      await page.getByLabel(`New ${label}`, { exact: true }).press('Enter')
      await page.locator(`#${field} option:checked`).filter({ hasText: value }).waitFor({ state: 'attached' })
    }
    await save()
    await see(`${code} saved.`)
    const saved = await find(route, code)
    for (const [field] of lookups) check(saved[field], `${field} not saved`)
  })
}

await step('Inline add: duplicate value shows the backend message', async () => {
  await goto('/items/new')
  await button('Add Unit (UOM)').click()
  await page.getByLabel('New Unit (UOM)').fill('Nos')
  await page.getByLabel('New Unit (UOM)').press('Enter')
  await see("'Nos' already exists in Unit (UOM).")
})

await step('Money: editing another field leaves large amounts exactly as stored', async () => {
  const code = `${RUN}-M`
  const [cost, price] = ['99999999999999.99', '999999999999999999.99']
  const { id } = await api('/items', 'POST', { itemCode: code, itemName: 'Money', purchaseCost: cost, sellingPrice: price })
  await goto(`/items/${id}/edit`)
  check(await page.locator('#purchaseCost').inputValue() === cost, 'purchase cost rounded in the form')
  check(await page.locator('#sellingPrice').inputValue() === price, 'selling price rounded in the form')
  await page.locator('#itemName').fill('Money renamed')
  await save()
  await see(`Item ${code} saved.`)
  await row(code).filter({ hasText: price }).waitFor()
  const stored = mysql(`select concat(item_name, '|', purchase_cost, '|', selling_price) from item_master where id = ${id}`)
  check(String(stored).includes(`Money renamed|${cost}|${price}`), `stored: ${stored}`)
})

await step('Validation: invisible mandatory text and bad email are rejected in the form', async () => {
  await goto('/customers/new')
  await page.locator('#custCode').fill(' ​')
  await page.locator('#custName').fill('ㅤ')
  await page.locator('#emailId').fill('a..b@c.com')
  let sent = false
  const watch = (r) => { if (r.method() === 'POST') sent = true }
  page.on('request', watch)
  await save()
  await see('Customer Code is required.')
  await see('Customer Name is required.')
  await see('Enter a valid email address.')
  page.off('request', watch)
  check(!sent, 'invalid form was submitted')
})

await step('Sign in: wrong password is refused; signing out returns to the sign-in screen', async () => {
  await button('Sign out').click()
  await page.getByLabel('Username').fill(env.ADMIN_USERNAME)
  await page.getByLabel('Password').fill('not-the-password')
  await button('Sign in').click()
  await see('Wrong username or password.')
  await signIn(page, WEB)
})

await step('Viewer: can read, sees no write controls, and the server refuses writes', async () => {
  await button('Sign out').click()
  await page.getByLabel('Username').waitFor()
  await signIn(page, WEB, 'VIEWER')
  await see('Read only')
  await goto('/items')
  await row('DEMO-ITEM-001').getByRole('link', { name: 'View' }).waitFor()
  for (const control of [link('+ Add Item'), link('Edit'), button('Delete')]) {
    check(await control.count() === 0, 'viewer sees a write control')
  }
  await goto('/items/new')
  await see('Your account is read-only.')
  const refused = await api('/lookups/units', 'POST', { name: `${RUN}-viewer` })
  check(refused.status === 403, 'viewer write was not refused')
  await button('Sign out').click()
  await page.getByLabel('Username').waitFor()
  await signIn(page, WEB)
})

await step('Expired session: sign in again over the form without losing what was typed', async () => {
  await goto('/customers/new')
  await page.locator('#custCode').fill(`${RUN}-EXP`)
  await page.locator('#custName').fill('Expired session')
  await page.context().clearCookies({ name: 'JSESSIONID' })
  await save()
  const dialog = page.getByRole('dialog', { name: 'Session expired' })
  await dialog.getByLabel('Username').fill(env.ADMIN_USERNAME)
  await dialog.getByLabel('Password').fill(env.ADMIN_PASSWORD)
  await dialog.getByRole('button', { name: 'Sign in' }).click()
  await dialog.waitFor({ state: 'hidden' })
  check(await page.locator('#custName').inputValue() === 'Expired session', 'typed input lost')
  await save()
  await see(`Customer ${RUN}-EXP saved.`)
})

await step('Lists and forms: delete banner, bad page number, taken code, section bar', async () => {
  const long = 'L'.repeat(200)
  await api('/customers', 'POST', { custCode: `${RUN}-UI`, custName: long })
  await goto(`/customers?q=${RUN}-UI&page=99`)
  await row(`${RUN}-UI`).waitFor()
  check(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth), 'long name overflows page')
  const table = page.locator('main table').first()
  check(await table.evaluate((t) => t.scrollWidth <= t.parentElement.clientWidth), 'long name pushes actions away')
  await goto('/customers/new')
  await page.locator('#custCode').fill(`${RUN}-UI`)
  await page.locator('#custName').fill('Duplicate')
  await save()
  await page.locator('#custCode[aria-invalid="true"]').waitFor()
  await goto('/items/new')
  await page.getByRole('navigation', { name: 'Form sections' }).getByRole('button', { name: 'Supplier and Customer Mappings' }).click()
  await page.waitForFunction(() => document.querySelector('[aria-label="Mappings"]').getBoundingClientRect().top < window.innerHeight)
  await goto(`/customers?q=${RUN}-UI`)
  await confirmDelete(`${RUN}-UI`)
  await see(`Customer ${RUN}-UI deleted.`)
})

// Clean up anything this run created.
for (const route of ['items', 'customers', 'suppliers']) {
  for (const r of (await api(`/${route}?q=${RUN}&size=100`)).content) await api(`/${route}/${r.id}`, 'DELETE')
}
await browser.close()
// Children before parents. app_user names its column differently.
mysql(['city', 'state', 'country', 'sub_category', 'category', 'manufacturer', 'colour', 'unit', 'branch',
  'customer_type', 'supplier_type', 'consignee'].map((t) => `delete from ${t} where name like '${RUN}%';`).join('')
  + `delete from app_user where username like '${RUN}%';`)
for (const r of results) console.log(r.join('  '))
console.log(`\n${results.filter((r) => r[0] === 'PASS').length}/${results.length} passed; run prefix ${RUN}`)
console.log('console errors/warnings:', consoleErrors.length ? consoleErrors : 'none')
process.exitCode = results.every((r) => r[0] === 'PASS') && !consoleErrors.length ? 0 : 1
