const fs = require('fs');
const path = require('path');
const { spawn, execFileSync } = require('child_process');
const ambiente = require('./ambiente');

const pastaEvidencias = path.join(ambiente.raiz, 'evidencias');
const arquivoPid = path.join(pastaEvidencias, 'aplicacao.pid');

const ESPERA_PORTA_LIVRE_MS = 20000;

async function status(caminho) {
  try {
    const resposta = await fetch(`${ambiente.baseUrl}${caminho}`, { redirect: 'manual' });
    return resposta.status;
  } catch (erro) {
    return 0;
  }
}

async function estaNoAr() {
  return (await status('/actuator/health')) === 200;
}

function porta() {
  return new URL(ambiente.baseUrl).port || '80';
}

function pidsNaPorta() {
  try {
    return execFileSync('lsof', ['-t', `-iTCP:${porta()}`, '-sTCP:LISTEN'], { encoding: 'utf8' })
      .trim()
      .split('\n')
      .filter(Boolean);
  } catch (erro) {
    return [];
  }
}

function processo(pid) {
  try {
    const [ppid, ...comando] = execFileSync('ps', ['-o', 'ppid=,command=', '-p', pid], { encoding: 'utf8' })
      .trim()
      .split(/\s+/);
    return { pid, ppid, comando: comando.join(' ') };
  } catch (erro) {
    return null;
  }
}

function ehJava(info) {
  return /\bjava\b/.test(info.comando);
}

function ehMaven(info) {
  return ehJava(info) && /plexus-classworlds|org\.codehaus\.plexus\.classworlds|maven/.test(info.comando);
}

function mavenDaRodadaAnterior() {
  if (!fs.existsSync(arquivoPid)) {
    return [];
  }
  const info = processo(fs.readFileSync(arquivoPid, 'utf8').trim());
  if (info && ehMaven(info)) {
    return [info];
  }
  return [];
}

function processosDaAplicacao() {
  const encontrados = new Map();
  for (const pid of pidsNaPorta()) {
    const info = processo(pid);
    if (!info) {
      continue;
    }
    if (!ehJava(info)) {
      throw new Error(
        `A porta ${porta()} está com um processo que não é java (pid ${pid}: ${info.comando}). O e2e não o encerra; libere a porta e rode de novo.`,
      );
    }
    encontrados.set(info.pid, info);
    const pai = processo(info.ppid);
    if (pai && ehMaven(pai)) {
      encontrados.set(pai.pid, pai);
    }
  }
  for (const info of mavenDaRodadaAnterior()) {
    encontrados.set(info.pid, info);
  }
  return [...encontrados.values()];
}

async function esperarPortaLivre() {
  const limite = Date.now() + ESPERA_PORTA_LIVRE_MS;
  while (pidsNaPorta().length > 0) {
    if (Date.now() > limite) {
      throw new Error(`A porta ${porta()} continua ocupada depois de encerrar a aplicação.`);
    }
    await new Promise((resolver) => setTimeout(resolver, 500));
  }
}

async function encerrar() {
  const processos = processosDaAplicacao();
  for (const info of processos) {
    try {
      process.kill(Number(info.pid), 'SIGKILL');
    } catch (erro) {
      if (erro.code !== 'ESRCH') {
        throw erro;
      }
    }
  }
  await esperarPortaLivre();
  fs.rmSync(arquivoPid, { force: true });
  return processos.map((info) => info.pid);
}

function ambienteDaAplicacao() {
  const herdado = Object.fromEntries(Object.entries(process.env).filter(([nome]) => !nome.startsWith('E2E_')));
  return {
    ...herdado,
    SERVER_PORT: porta(),
    LOJA_DB_URL: `jdbc:postgresql://${ambiente.banco.host}:${ambiente.banco.porta}/${ambiente.banco.nome}`,
    LOJA_DB_USUARIO: ambiente.banco.usuario,
    LOJA_DB_SENHA: ambiente.banco.senha,
    LOJA_BO_ADMIN_LOGIN: ambiente.admin.login,
    LOJA_BO_ADMIN_SENHA: ambiente.admin.senha,
    LOJA_BO_COOKIE_SEGURO: 'false',
    LOJA_IMAGENS_ENDPOINT: ambiente.imagens.endpoint,
    LOJA_IMAGENS_BUCKET: ambiente.imagens.bucket,
    LOJA_IMAGENS_CHAVE_ACESSO: ambiente.imagens.chaveAcesso,
    LOJA_IMAGENS_CHAVE_SECRETA: ambiente.imagens.chaveSecreta,
  };
}

function subir() {
  fs.mkdirSync(pastaEvidencias, { recursive: true });
  const log = fs.openSync(path.join(pastaEvidencias, 'aplicacao.log'), 'w');
  const filho = spawn('./mvnw', ['spring-boot:run'], {
    cwd: ambiente.raizRepositorio,
    detached: true,
    stdio: ['ignore', log, log],
    env: ambienteDaAplicacao(),
  });
  filho.unref();
  fs.writeFileSync(arquivoPid, String(filho.pid));
  return filho.pid;
}

async function esperarFicarNoAr() {
  const limite = Date.now() + ambiente.timeoutAplicacaoMs;
  while (Date.now() < limite) {
    if (await estaNoAr()) {
      return;
    }
    await new Promise((resolver) => setTimeout(resolver, 3000));
  }
  throw new Error(`Aplicação não ficou no ar em ${ambiente.timeoutAplicacaoMs / 1000}s. Veja e2e/evidencias/aplicacao.log.`);
}

module.exports = { encerrar, subir, esperarFicarNoAr, porta };
