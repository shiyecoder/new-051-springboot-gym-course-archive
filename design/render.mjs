/**
 * 设计稿出图：把 design/mocks/*.html 逐张截成 design/pages/*.png。
 * 必须在 frontend/ 下执行（puppeteer-core 装在 frontend/node_modules）：
 *   cd frontend && node ../design/render.mjs
 */
import path from 'node:path'
import { fileURLToPath, pathToFileURL } from 'node:url'
import { createRequire } from 'node:module'

const HERE = path.dirname(fileURLToPath(import.meta.url))
const require = createRequire(path.join(HERE, '..', 'frontend', 'package.json'))
const puppeteer = require('puppeteer-core')

const PAGES = [
  ['login.html', '01-login'],
  ['admin-dashboard.html', '02-admin-dashboard'],
  ['admin-members.html', '03-admin-members'],
  ['coach-workbench.html', '04-coach-workbench'],
  ['portal-home.html', '05-portal-home'],
  ['portal-booking.html', '06-portal-booking']
]

const browser = await puppeteer.launch({
  executablePath: 'C:/Program Files/Google/Chrome/Application/chrome.exe',
  headless: 'new',
  args: ['--no-sandbox', '--hide-scrollbars']
})
const page = await browser.newPage()
await page.setViewport({ width: 1440, height: 900 })
for (const [file, name] of PAGES) {
  const url = pathToFileURL(path.join(HERE, 'mocks', file)).href
  await page.goto(url, { waitUntil: 'networkidle2' })
  await new Promise(r => setTimeout(r, 350))
  const out = path.join(HERE, 'pages', name + '.png')
  await page.screenshot({ path: out })
  console.log('shot', name)
}
await browser.close()
