import { test, expect } from '@playwright/test'
import {
  createAdminViaApi,
  createEmployeeViaApi,
  loginThroughUi,
} from './support/helpers'

test.describe('Login', () => {
  test('sucesso: administrador entra pela tela inicial e vê o menu completo', async ({ page, request }) => {
    const admin = await createAdminViaApi(request)

    await page.goto('/')
    await page.getByRole('button', { name: 'Entrar' }).click()
    await expect(page).toHaveURL(/\/entrar$/)

    await page.getByLabel('E-mail').fill(admin.email)
    await page.getByLabel('Senha', { exact: true }).fill(admin.password)
    await page.getByRole('button', { name: 'Entrar' }).click()

    await expect(page).toHaveURL(/\/app$/)
    await expect(page.getByRole('heading', { name: 'Olá, QA!' })).toBeVisible()
    await expect(page.getByRole('link', { name: 'Funcionários' })).toBeVisible()
  })

  test('sucesso: funcionário cadastrado pelo administrador entra sem acesso à equipe', async ({ page, request }) => {
    const admin = await createAdminViaApi(request)
    const employee = await createEmployeeViaApi(request, admin.token)

    await loginThroughUi(page, employee)

    await expect(page.getByRole('heading', { name: 'Olá, Funcionario' })).toBeVisible()
    await expect(page.getByRole('link', { name: 'Leads' })).toBeVisible()
    await expect(page.getByRole('link', { name: 'Funcionários' })).toHaveCount(0)
  })

  test('falha: senha incorreta mantém o usuário na tela de login', async ({ page, request }) => {
    const admin = await createAdminViaApi(request)

    await page.goto('/')
    await page.getByRole('button', { name: 'Entrar' }).click()
    await page.getByLabel('E-mail').fill(admin.email)
    await page.getByLabel('Senha', { exact: true }).fill('SenhaErrada@123')
    await page.getByRole('button', { name: 'Entrar' }).click()

    await expect(page.getByRole('alert')).toContainText('Não foi possível entrar')
    await expect(page).toHaveURL(/\/entrar$/)
  })
})
