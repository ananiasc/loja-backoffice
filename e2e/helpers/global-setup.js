const path = require('path');
const ambiente = require('./ambiente');
const aplicacao = require('./aplicacao');
const banco = require('./banco');
const armazenamento = require('./armazenamento');

module.exports = async () => {
  const encerrados = await aplicacao.encerrar();
  if (encerrados.length > 0) {
    console.log(`Aplicação anterior na porta ${aplicacao.porta()} encerrada (pids ${encerrados.join(', ')}).`);
  }

  const pid = aplicacao.subir();
  console.log(`Subindo com ./mvnw spring-boot:run na porta ${aplicacao.porta()}, pid ${pid}.`);
  await aplicacao.esperarFicarNoAr();
  console.log(`Aplicação no ar em ${ambiente.baseUrl}.`);

  const saida = banco.executarArquivo(path.join(ambiente.raiz, 'sql', 'limpar-cenario-e2e.sql'));
  console.log(`Limpeza dos usuários, perfis, produtos e categorias e2e: ${saida.trim() || 'ok'}`);
  const imagens = await armazenamento.apagarImagensDeTeste();
  console.log(`Imagens e2e- apagadas do bucket antes da rodada: ${imagens}.`);
};
