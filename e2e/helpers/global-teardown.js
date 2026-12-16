const path = require('path');
const ambiente = require('./ambiente');
const aplicacao = require('./aplicacao');
const banco = require('./banco');
const armazenamento = require('./armazenamento');

module.exports = async () => {
  banco.executarArquivo(path.join(ambiente.raiz, 'sql', 'limpar-cenario-e2e.sql'));
  const imagens = await armazenamento.apagarImagensDeTeste();
  const sobras = await armazenamento.imagensDeTeste();
  if (sobras.length > 0) {
    throw new Error(`Sobraram imagens e2e- no bucket: ${sobras.join(', ')}`);
  }
  const encerrados = await aplicacao.encerrar();
  console.log(
    `Usuários, perfis, produtos e categorias e2e apagados; ${imagens} imagens e2e- apagadas do bucket; aplicação encerrada (pids ${encerrados.join(', ') || 'nenhum'}); porta ${aplicacao.porta()} livre.`,
  );
};
