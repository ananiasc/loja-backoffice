const path = require('path');
const ambiente = require('./ambiente');
const aplicacao = require('./aplicacao');
const banco = require('./banco');

module.exports = async () => {
  banco.executarArquivo(path.join(ambiente.raiz, 'sql', 'limpar-cenario-e2e.sql'));
  const encerrados = await aplicacao.encerrar();
  console.log(
    `Usuários, perfis, produtos e categorias e2e apagados; aplicação encerrada (pids ${encerrados.join(', ') || 'nenhum'}); porta ${aplicacao.porta()} livre.`,
  );
};
