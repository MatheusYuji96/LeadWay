# Testes E2E (Playwright)

Testes de ponta a ponta que exercitam a interface real do LeadWay, localizando
os elementos como o usuário os vê (`getByRole`, `getByLabel`).

## Pré-requisitos

- Backend Spring rodando em `http://localhost:8080` (o Vite faz proxy de `/api`).
- Frontend em `http://localhost:5173` — se não estiver no ar, o Playwright sobe
  o `npm run dev` automaticamente.

Os testes criam as próprias massas via API (administradores e funcionários) e
usam e-mails/telefones/CNPJs únicos a cada execução, então a suíte pode rodar
repetidamente contra o mesmo banco.

## Como rodar

```bash
npm run test:e2e                             # headless
npm run test:e2e:ui                          # Playwright UI (modo interativo)
npx playwright test tests/cadastro.spec.js   # um arquivo
npx playwright test -g "login"               # por nome
```

## Cenários

| Arquivo | Cenários |
| --- | --- |
| `tests/cadastro.spec.js` | Sucesso do cadastro de conta + falhas (e-mail inválido, senha fraca, senhas diferentes, telefone inválido, e-mail já cadastrado). |
| `tests/novo-funcionario.spec.js` | Administrador cadastra um funcionário pelo menu lateral + validação do primeiro passo. |
| `tests/cadastro-lead.spec.js` | Cadastro completo de empresa (CNPJ, endereço, qualificação e contato) + falhas de CNPJ e campos obrigatórios. |
| `tests/login.spec.js` | Login do administrador, login do funcionário (sem acesso ao menu Equipe) e senha incorreta. |

## CNPJ

O cadastro de lead gera um CNPJ válido e novo a cada execução, porque o backend
não permite reaproveitar um CNPJ já cadastrado. Para usar um CNPJ específico
(ex.: `16.221.228/0001-41` das instruções) em um banco sem esse registro:

```bash
LEAD_CNPJ=16.221.228/0001-41 npm run test:e2e
```

## Estrutura

- `tests/support/helpers.js` — massas, criação de usuários via API e fluxos de
  login/cadastro usados como preparação dos cenários.
- `playwright.config.js` — `baseURL`, execução sequencial (`workers: 1`) e
  reaproveitamento do servidor de desenvolvimento.
