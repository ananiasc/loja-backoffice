const path = require('path');
require('dotenv').config({ path: path.join(__dirname, '..', '.env'), quiet: true });

const OBRIGATORIAS = [
  'E2E_BASE_URL',
  'E2E_ADMIN_LOGIN',
  'E2E_ADMIN_SENHA',
  'E2E_DB_HOST',
  'E2E_DB_PORT',
  'E2E_DB_NOME',
  'E2E_DB_USUARIO',
  'E2E_DB_SENHA',
  'E2E_IMAGENS_ENDPOINT',
  'E2E_IMAGENS_BUCKET',
  'E2E_IMAGENS_CHAVE_ACESSO',
  'E2E_IMAGENS_CHAVE_SECRETA',
];

const faltando = OBRIGATORIAS.filter((nome) => !process.env[nome]);
if (faltando.length > 0) {
  throw new Error(`Variáveis obrigatórias ausentes em e2e/.env: ${faltando.join(', ')}`);
}

module.exports = {
  raiz: path.join(__dirname, '..'),
  raizRepositorio: path.join(__dirname, '..', '..'),
  baseUrl: process.env.E2E_BASE_URL.replace(/\/$/, ''),
  admin: { login: process.env.E2E_ADMIN_LOGIN, senha: process.env.E2E_ADMIN_SENHA },
  timeoutAplicacaoMs: Number(process.env.E2E_APP_TIMEOUT_SEGUNDOS || 240) * 1000,
  banco: {
    host: process.env.E2E_DB_HOST,
    porta: process.env.E2E_DB_PORT,
    nome: process.env.E2E_DB_NOME,
    usuario: process.env.E2E_DB_USUARIO,
    senha: process.env.E2E_DB_SENHA,
  },
  imagens: {
    endpoint: process.env.E2E_IMAGENS_ENDPOINT.replace(/\/$/, ''),
    bucket: process.env.E2E_IMAGENS_BUCKET,
    chaveAcesso: process.env.E2E_IMAGENS_CHAVE_ACESSO,
    chaveSecreta: process.env.E2E_IMAGENS_CHAVE_SECRETA,
  },
};
