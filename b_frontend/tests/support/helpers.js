import { expect } from '@playwright/test'

export const PASSWORD = 'LeadWay@123'
export const ADMIN_FIRST_NAME = 'QA'

let counter = 0

/** Sufixo único por execução, para não colidir com massas de execuções anteriores. */
function uniqueSuffix() {
  counter += 1
  return `${Date.now().toString(36)}${counter.toString(36)}${Math.random().toString(36).slice(2, 6)}`
}

export function uniqueEmail(prefix = 'qa') {
  return `${prefix}.${uniqueSuffix()}@leadway.test`
}

export function uniquePhone() {
  const random = String(Math.floor(Math.random() * 1e8)).padStart(8, '0')
  return `119${random}`
}

export function uniqueCode(prefix = 'QA') {
  return `${prefix}-${uniqueSuffix().slice(-6).toUpperCase()}`
}

export function adminData(overrides = {}) {
  return {
    name: `${ADMIN_FIRST_NAME} Admin ${uniqueSuffix().slice(-4).toUpperCase()}`,
    email: uniqueEmail('admin'),
    phone: uniquePhone(),
    password: PASSWORD,
    confirmPassword: PASSWORD,
    ...overrides,
  }
}

export function employeeData(overrides = {}) {
  return {
    name: `Funcionario QA ${uniqueSuffix().slice(-4).toUpperCase()}`,
    email: uniqueEmail('funcionario'),
    phone: uniquePhone(),
    password: PASSWORD,
    confirmPassword: PASSWORD,
    code: uniqueCode('FUN'),
    region: 'Grande São Paulo',
    role: 'VENDEDOR',
    ...overrides,
  }
}

/**
 * Gera um CNPJ válido (dígitos verificadores corretos) e único a cada execução.
 * O CNPJ 16.221.228/0001-41 das instruções pode ser usado definindo a variável
 * de ambiente LEAD_CNPJ (ele só pode ser cadastrado uma vez no banco).
 */
export function generateCnpj() {
  const base = Array.from({ length: 12 }, () => Math.floor(Math.random() * 10))
  if (base.every((digit) => digit === base[0])) base[0] = (base[0] + 1) % 10

  const checkDigit = (digits) => {
    const weights = digits.length === 12
      ? [5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2]
      : [6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2]
    const sum = weights.reduce((acc, weight, index) => acc + digits[index] * weight, 0)
    const rest = sum % 11
    return rest < 2 ? 0 : 11 - rest
  }

  const first = checkDigit(base)
  const second = checkDigit([...base, first])
  return [...base, first, second].join('')
}

async function readJson(response, label) {
  const body = await response.text()
  expect(response.status(), `${label}: ${body}`).toBeLessThan(300)
  try {
    return JSON.parse(body)
  } catch {
    return null
  }
}

/** Cria um administrador direto pela API (mesmo endpoint usado pela tela de cadastro). */
export async function createAdminViaApi(request, overrides = {}) {
  const data = adminData(overrides)
  const response = await request.post('/api/auth', {
    data: {
      nome: data.name,
      email: data.email,
      senha: data.password,
      confirmarSenha: data.confirmPassword,
      telefone: data.phone,
    },
  })
  const user = await readJson(response, 'cadastro de administrador via API')
  return { ...data, ...user }
}

/** Cria um funcionário (vendedor) usando o token do administrador. */
export async function createEmployeeViaApi(request, token, overrides = {}) {
  const data = employeeData(overrides)
  const response = await request.post('/api/vendedores', {
    headers: { Authorization: `Bearer ${token}` },
    data: {
      nome: data.name,
      telefone: data.phone,
      email: data.email,
      senha: data.password,
      codVendedor: data.code,
      regiao: data.region,
      cargo: data.role,
      ativo: true,
    },
  })
  const user = await readJson(response, 'cadastro de funcionário via API')
  return { ...data, ...user }
}

/** Abre a tela de cadastro partindo da página inicial, como o usuário faz. */
export async function openSignup(page) {
  await page.goto('/')
  await page.getByRole('button', { name: 'Criar conta', exact: true }).click()
  await expect(page).toHaveURL(/\/cadastro$/)
  await expect(page.getByRole('heading', { name: 'Criar conta' })).toBeVisible()
}

/** Preenche os campos do formulário de cadastro. */
export async function fillSignupForm(page, data) {
  await page.getByLabel('Nome completo').fill(data.name)
  await page.getByLabel('Telefone').fill(data.phone)
  await page.getByLabel('E-mail').fill(data.email)
  await page.getByLabel('Senha', { exact: true }).fill(data.password)
  await page.getByLabel('Confirmar senha', { exact: true }).fill(data.confirmPassword ?? data.password)
}

/** Preenche nome/telefone/e-mail do primeiro passo do cadastro. */
export async function fillSignupBasics(page, data) {
  await page.getByLabel('Nome completo').fill(data.name)
  await page.getByLabel('Telefone').fill(data.phone)
  await page.getByLabel('E-mail').fill(data.email)
}

/**
 * Faz login pela interface, partindo da página inicial.
 * Pode ser usado para autenticar tanto administradores quanto funcionários.
 */
export async function loginThroughUi(page, { email, password }) {
  await page.goto('/')
  await page.getByRole('button', { name: 'Entrar' }).click()
  await expect(page).toHaveURL(/\/entrar$/)

  await page.getByLabel('E-mail').fill(email)
  await page.getByLabel('Senha', { exact: true }).fill(password)
  await page.getByRole('button', { name: 'Entrar' }).click()

  await expect(page).toHaveURL(/\/app$/)
  await expect(page.getByRole('heading', { name: /^Olá,/ })).toBeVisible()
}

/** Abre o wizard de cadastro de empresa a partir do menu inicial do administrador. */
export async function openNewLeadWizard(page) {
  await page.getByRole('button', { name: 'Novo lead' }).click()
  await expect(page).toHaveURL(/\/app\/leads$/)
  await page.getByRole('button', { name: 'Cadastrar empresa' }).click()
  await expect(page.getByText('Passo 1 de 5')).toBeVisible()
}
