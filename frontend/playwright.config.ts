import {defineConfig} from '@playwright/test'
export default defineConfig({testDir:'tests',timeout:180000,workers:1,reporter:'list',use:{baseURL:'http://127.0.0.1:8262',channel:process.env.BROWSER_CHANNEL||'chrome',actionTimeout:4500,screenshot:'only-on-failure'}})
