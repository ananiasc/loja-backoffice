const { execFileSync } = require('child_process');
const ambiente = require('./ambiente');

function variaveis(valores) {
  return Object.entries(valores).flatMap(([nome, valor]) => ['-v', `${nome}=${valor}`]);
}

function psql(argumentos) {
  return execFileSync(
    'psql',
    [
      '-h', ambiente.banco.host,
      '-p', ambiente.banco.porta,
      '-U', ambiente.banco.usuario,
      '-d', ambiente.banco.nome,
      '-X',
      '-A',
      '-t',
      '-q',
      '-v', 'ON_ERROR_STOP=1',
      '-v', `admin=${ambiente.admin.login}`,
      ...argumentos,
    ],
    { env: { ...process.env, PGPASSWORD: ambiente.banco.senha }, encoding: 'utf8' },
  );
}

function executarArquivo(caminho, valores = {}) {
  return psql([...variaveis(valores), '-f', caminho]).trim();
}

function consultar(sql) {
  return psql(['-c', sql]).trim();
}

function consultarJson(sql) {
  return JSON.parse(consultar(`select coalesce(json_agg(t), '[]'::json) from (${sql}) t`));
}

module.exports = { executarArquivo, consultar, consultarJson };
