import { test, expect } from '@playwright/test'
import {
  PASSWORD,
  createAdminViaApi,
  employeeData,
  loginThroughUi,
} from './support/helpers'

test.describe('Novo funcionário', () => {
  test('sucesso: administrador cadastra um funcionário pelo menu lateral', async ({ page, request }) => {
    const admin = await createAdminViaApi(request)
    const employee = employeeData()

    await loginThroughUi(page, admin)

    await page.getByRole('link', { name: 'Funcionários' }).click()
    await expect(page).toHaveURL(/\/app\/equipe$/)
    await expect(page.getByRole('heading', { name: 'Equipe' })).toBeVisible()

    await page.getByRole('button', { name: 'Novo representante' }).click()
    await expect(page.getByText('Passo 1 de 4')).toBeVisible()

    // Passo 1 — dados pessoais
    await page.getByLabel('Nome completo').fill(employee.name)
    await page.getByLabel('E-mail').fill(employee.email)
    await page.getByLabel('Telefone').fill(employee.phone)
    await page.getByRole('button', { name: 'Continuar' }).click()

    // Passo 2 — código e região
    await expect(page.getByText('Passo 2 de 4')).toBeVisible()
    await page.getByLabel('Código do representante').fill(employee.code)
    await page.getByLabel('Região').selectOption(employee.region)
    await page.getByLabel('Cargo').selectOption({ label: 'Vendedor' })
    await page.getByRole('button', { name: 'Continuar' }).click()

    // Passo 3 — acesso
    await expect(page.getByText('Passo 3 de 4')).toBeVisible()
    await page.getByLabel('Senha', { exact: true }).fill(PASSWORD)
    await page.getByLabel('Confirmar senha', { exact: true }).fill(PASSWORD)
    await page.getByRole('button', { name: 'Continuar' }).click()

    // Passo 4 — revisão
    await expect(page.getByText('Passo 4 de 4')).toBeVisible()
    await expect(page.getByRole('main')).toContainText(employee.name)
    await expect(page.getByRole('main')).toContainText(employee.email)
    await page.getByRole('button', { name: 'Cadastrar funcionário' }).click()

    await expect(page.getByRole('heading', { name: 'Representante adicionado!' })).toBeVisible()
    await page.getByRole('button', { name: 'Fechar' }).click()

    // O novo funcionário passa a aparecer na listagem da equipe.
    await expect(page.getByText(employee.name).first()).toBeVisible()
  })

  test('falha: primeiro passo exige nome, e-mail e telefone', async ({ page, request }) => {
    const admin = await createAdminViaApi(request)

    await loginThroughUi(page, admin)
    await page.getByRole('link', { name: 'Funcionários' }).click()
    await page.getByRole('button', { name: 'Novo representante' }).click()

    await page.getByRole('button', { name: 'Continuar' }).click()

    await expect(page.getByText('O nome é obrigatório.').first()).toBeVisible()
    await expect(page.getByText('O e-mail é obrigatório.').first()).toBeVisible()
    await expect(page.getByText('O telefone é obrigatório.').first()).toBeVisible()
    await expect(page.getByText('Passo 1 de 4')).toBeVisible()
  })
})
