import { test, expect } from '@playwright/test'
import {
  createAdminViaApi,
  generateCnpj,
  loginThroughUi,
  openNewLeadWizard,
  uniqueEmail,
  uniquePhone,
} from './support/helpers'

function cnpjDoCenario() {
  // Por padrão gera um CNPJ válido e novo a cada execução (o backend não
  // permite reaproveitar um CNPJ). Para usar o CNPJ das instruções
  // (16.221.228/0001-41), rode com LEAD_CNPJ em um banco sem esse registro.
  return String(process.env.LEAD_CNPJ || generateCnpj()).replace(/\D/g, '')
}

test.describe('Cadastro de lead (empresa)', () => {
  test('sucesso: cadastra a empresa com endereço, qualificação e contato', async ({ page, request }) => {
    const admin = await createAdminViaApi(request)
    const tag = Date.now().toString(36).toUpperCase()
    const company = {
      cnpj: cnpjDoCenario(),
      razaoSocial: `QA Empresa ${tag} LTDA`,
      nomeFantasia: `QA ${tag}`,
      email: uniqueEmail('empresa'),
      phone: uniquePhone(),
    }
    const contact = {
      nome: `Contato QA ${tag}`,
      cargo: 'Analista',
      email: uniqueEmail('contato'),
      whatsapp: uniquePhone(),
    }

    await loginThroughUi(page, admin)
    await openNewLeadWizard(page)

    // Passo 1 — empresa
    await page.getByLabel('CNPJ').fill(company.cnpj)
    await page.getByLabel('Setor').selectOption({ label: 'Tecnologia' })
    await page.getByLabel('Razão social').fill(company.razaoSocial)
    await page.getByLabel('Nome fantasia').fill(company.nomeFantasia)
    await page.getByLabel('E-mail corporativo').fill(company.email)
    await page.getByLabel('Telefone').fill(company.phone)
    await page.getByRole('button', { name: 'Continuar' }).click()

    // Passo 2 — endereço
    await expect(page.getByText('Passo 2 de 5')).toBeVisible()
    await page.getByLabel('Rua').fill('Rua Corinto')
    await page.getByLabel('Número').fill('100')
    await page.getByLabel('CEP').fill('07985260')
    await page.getByLabel('Bairro').fill('Jardim Alegria')
    await page.getByLabel('Cidade').fill('Francisco Morato')
    await page.getByLabel('Estado').fill('SP')
    await expect(page.getByLabel('País')).toHaveValue('Brasil')
    await page.getByRole('button', { name: 'Continuar' }).click()

    // Passo 3 — responsável e qualificação
    await expect(page.getByText('Passo 3 de 5')).toBeVisible()
    await expect(page.getByLabel('Vendedor responsável')).toHaveValue(String(admin.id))
    await page.getByLabel('Etapa do funil').selectOption({ label: 'Qualificação' })
    await page.getByLabel('Potencial').selectOption({ label: '4 estrelas' })
    await page.getByLabel('Prioridade').selectOption({ label: 'Alta' })
    await page.getByRole('button', { name: 'Continuar' }).click()

    // Passo 4 — contatos
    await expect(page.getByText('Passo 4 de 5')).toBeVisible()
    await page.getByRole('button', { name: 'Adicionar contato' }).click()
    await page.getByLabel('Nome do contato').fill(contact.nome)
    await page.getByLabel('Cargo').fill(contact.cargo)
    await page.getByLabel('E-mail *').fill(contact.email)
    await page.getByLabel('WhatsApp').fill(contact.whatsapp)
    await page.getByLabel('Classificação').selectOption({ label: 'Principal' })
    await page.getByRole('button', { name: 'Continuar' }).click()

    // Passo 5 — revisão
    await expect(page.getByText('Passo 5 de 5')).toBeVisible()
    await expect(page.getByRole('main')).toContainText(company.razaoSocial)
    await expect(page.getByRole('main')).toContainText(company.email)
    await page.getByRole('button', { name: 'Criar empresa' }).click()

    await expect(page.getByRole('heading', { name: 'Empresa cadastrada com sucesso!' })).toBeVisible()
    await page.getByRole('button', { name: 'Fechar' }).click()

    // A empresa criada passa a aparecer na listagem de leads.
    await expect(page.getByText(company.nomeFantasia).first()).toBeVisible()
  })

  test('falha: não avança com CNPJ de dígitos verificadores inválidos', async ({ page, request }) => {
    const admin = await createAdminViaApi(request)
    const tag = Date.now().toString(36).toUpperCase()

    await loginThroughUi(page, admin)
    await openNewLeadWizard(page)

    await page.getByLabel('CNPJ').fill('16221228000140')
    await page.getByLabel('Setor').selectOption({ label: 'Tecnologia' })
    await page.getByLabel('Razão social').fill(`QA Invalida ${tag} LTDA`)
    await page.getByLabel('Nome fantasia').fill(`QA Invalida ${tag}`)
    await page.getByLabel('E-mail corporativo').fill(uniqueEmail('empresa.invalida'))
    await page.getByLabel('Telefone').fill(uniquePhone())
    await page.getByRole('button', { name: 'Continuar' }).click()

    await expect(page.getByText('Os dígitos verificadores do CNPJ estão incorretos. Confira o número informado.')).toBeVisible()
    await expect(page.getByText('Revise os campos indicados antes de continuar.')).toBeVisible()
    await expect(page.getByText('Passo 1 de 5')).toBeVisible()
  })

  test('falha: campos obrigatórios do primeiro passo são cobrados', async ({ page, request }) => {
    const admin = await createAdminViaApi(request)

    await loginThroughUi(page, admin)
    await openNewLeadWizard(page)
    await page.getByRole('button', { name: 'Continuar' }).click()

    await expect(page.getByText('Razão social é obrigatório.').first()).toBeVisible()
    await expect(page.getByText('Nome fantasia é obrigatório.').first()).toBeVisible()
    await expect(page.getByText('E-mail corporativo é obrigatório.').first()).toBeVisible()
    await expect(page.getByText('Passo 1 de 5')).toBeVisible()
  })
})
