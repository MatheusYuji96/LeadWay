import { test, expect } from '@playwright/test'
import {
  PASSWORD,
  adminData,
  createAdminViaApi,
  fillSignupBasics,
  fillSignupForm,
  openSignup,
} from './support/helpers'

test.describe('Cadastro de conta', () => {
  test('sucesso: cria a conta do administrador e entra no sistema', async ({ page }) => {
    const data = adminData()

    await openSignup(page)
    await fillSignupForm(page, data)
    await page.getByRole('button', { name: 'Criar conta' }).click()

    await expect(page).toHaveURL(/\/app$/)
    await expect(page.getByRole('heading', { name: 'Olá, QA!' })).toBeVisible()
    await expect(page.getByRole('link', { name: 'Funcionários' })).toBeVisible()
  })

  test('falha: e-mail em formato inválido', async ({ page }) => {
    await openSignup(page)
    await fillSignupForm(page, adminData({ email: 'email-invalido' }))
    await page.getByRole('button', { name: 'Criar conta' }).click()

    await expect(page.getByRole('alert')).toContainText('Informe um e-mail válido.')
    await expect(page).toHaveURL(/\/cadastro$/)
  })

  test('falha: senha fraca (sem maiúscula e sem caractere especial)', async ({ page }) => {
    await openSignup(page)
    await fillSignupForm(page, adminData({ password: 'senha123', confirmPassword: 'senha123' }))
    await page.getByRole('button', { name: 'Criar conta' }).click()

    await expect(page.getByRole('alert')).toContainText('Senha fraca')
    await expect(page).toHaveURL(/\/cadastro$/)
  })

  test('falha: confirmação de senha diferente da senha', async ({ page }) => {
    await openSignup(page)
    await fillSignupForm(page, adminData({ confirmPassword: 'OutraSenha@123' }))
    await page.getByRole('button', { name: 'Criar conta' }).click()

    await expect(page.getByRole('alert')).toContainText('As senhas não coincidem.')
    await expect(page).toHaveURL(/\/cadastro$/)
  })

  test('falha: telefone sem os 11 dígitos exigidos', async ({ page }) => {
    await openSignup(page)
    await fillSignupBasics(page, adminData({ phone: '119999' }))
    await page.getByLabel('Senha', { exact: true }).fill(PASSWORD)
    await page.getByLabel('Confirmar senha', { exact: true }).fill(PASSWORD)
    await page.getByRole('button', { name: 'Criar conta' }).click()

    await expect(page.getByRole('alert')).toContainText('Informe um telefone válido com DDD e 11 dígitos.')
    await expect(page).toHaveURL(/\/cadastro$/)
  })

  test('falha: e-mail já cadastrado no sistema', async ({ page, request }) => {
    const existing = await createAdminViaApi(request)

    await openSignup(page)
    await fillSignupForm(page, adminData({ email: existing.email }))
    await page.getByRole('button', { name: 'Criar conta' }).click()

    await expect(page.getByRole('alert')).toContainText('Verifique os dados')
    await expect(page).toHaveURL(/\/cadastro$/)
  })
})
