const path = require('path');
const crypto = require('crypto');
const ambiente = require('./ambiente');
const banco = require('./banco');

const CODIGOS = [
  'INICIO_VISUALIZAR', 'APARENCIA_ALTERAR',
  'PRODUTO_VISUALIZAR', 'PRODUTO_INCLUIR', 'PRODUTO_ALTERAR', 'PRODUTO_EXCLUIR',
  'CATEGORIA_VISUALIZAR', 'CATEGORIA_INCLUIR', 'CATEGORIA_ALTERAR', 'CATEGORIA_EXCLUIR',
  'USUARIO_VISUALIZAR', 'USUARIO_INCLUIR', 'USUARIO_ALTERAR', 'USUARIO_EXCLUIR',
  'PERFIL_VISUALIZAR', 'PERFIL_INCLUIR', 'PERFIL_ALTERAR', 'PERFIL_EXCLUIR',
  'SESSAO_VISUALIZAR', 'SESSAO_ENCERRAR', 'MONITORAMENTO_VISUALIZAR',
];

const PADROES_DE_TESTE = { 'e2e.%': "'e2e.%'", 'e2e %': "'e2e %'" };

function arquivo(nome) {
  return path.join(ambiente.raiz, 'sql', nome);
}

function unico(prefixo) {
  return `${prefixo}${crypto.randomUUID().slice(0, 8)}`.toLowerCase();
}

function id(valor) {
  const numero = Number(valor);
  if (!Number.isInteger(numero) || numero <= 0) {
    throw new Error(`Id inválido no cenário de teste: ${valor}`);
  }
  return numero;
}

function texto(valor) {
  if (!/^[A-Za-zÀ-ú0-9 ._@-]+$/.test(valor)) {
    throw new Error(`Texto fora do padrão do cenário de teste: ${valor}`);
  }
  return `'${valor}'`;
}

function criarPerfil(nome, codigos, ativo) {
  const desconhecidos = codigos.filter((codigo) => !CODIGOS.includes(codigo));
  if (desconhecidos.length > 0) {
    throw new Error(`Permissão desconhecida no cenário: ${desconhecidos.join(', ')}`);
  }
  const criado = banco.executarArquivo(arquivo('criar-perfil-e2e.sql'), {
    nome,
    codigos: codigos.join(','),
    ativo: String(ativo),
  });
  return { id: id(criado), nome };
}

function perfil(...codigos) {
  return criarPerfil(unico('e2e perfil '), codigos, true);
}

function perfilChamado(nome, ...codigos) {
  return criarPerfil(nome, codigos, true);
}

function perfilInativo() {
  return criarPerfil(unico('e2e inativo '), ['INICIO_VISUALIZAR'], false);
}

function perfilAdministrador() {
  return { id: id(banco.consultar('select id from backoffice.perfil where administrador order by id limit 1')) };
}

function usuarioChamado(login, ...perfis) {
  const criado = banco.executarArquivo(arquivo('criar-usuario-e2e.sql'), {
    login,
    perfis: perfis.map((perfil) => id(perfil.id)).join(','),
  });
  return { id: id(criado), login, nome: `Nome ${login}` };
}

function usuario(...perfis) {
  return usuarioChamado(unico('e2e.u'), ...perfis);
}

function doTeste(padrao, coluna) {
  return `${coluna} like ${PADROES_DE_TESTE[padrao]}`;
}

function inativar(alvo) {
  banco.consultar(`update backoffice.usuario set ativo = false, versao = versao + 1 where id = ${id(alvo.id)} and ${doTeste('e2e.%', 'login')}`);
  return alvo;
}

function renomear(alvo, nome) {
  banco.consultar(`update backoffice.usuario set nome = ${texto(nome)}, versao = versao + 1 where id = ${id(alvo.id)} and ${doTeste('e2e.%', 'login')}`);
}

function trocarPerfis(alvo, perfil) {
  banco.consultar(`delete from backoffice.usuario_perfil where id_usuario = (select id from backoffice.usuario where id = ${id(alvo.id)} and ${doTeste('e2e.%', 'login')})`);
  banco.consultar(`insert into backoffice.usuario_perfil (id_usuario, id_perfil)
    select u.id, ${id(perfil.id)} from backoffice.usuario u where u.id = ${id(alvo.id)} and ${doTeste('e2e.%', 'u.login')}`);
  banco.consultar(`update backoffice.usuario set versao = versao + 1 where id = ${id(alvo.id)} and ${doTeste('e2e.%', 'login')}`);
}

function tornarAdministrador(alvo) {
  banco.consultar(`update backoffice.perfil set administrador = true, versao = versao + 1 where id = ${id(alvo.id)} and ${doTeste('e2e %', 'nome')}`);
}

function categoria() {
  const nome = unico('e2e categoria ');
  const slug = nome.replace(/ /g, '-');
  const criada = banco.consultar(`insert into public.categoria (nome, slug) values (${texto(nome)}, ${texto(slug)}) returning id`);
  return { id: id(criada), nome };
}

function inativarCategoria(alvo) {
  banco.consultar(`update public.categoria set ativo = false, versao = versao + 1
    where id = ${id(alvo.id)} and nome like ${PADROES_DE_TESTE['e2e %']}`);
}

function categoriaNoBanco(nome) {
  const linha = banco.consultar(`select c.slug || '|' || c.ativo from public.categoria c
    where c.nome = ${texto(nome)} and c.nome like ${PADROES_DE_TESTE['e2e %']}`);
  if (!linha) {
    return null;
  }
  const [slug, ativo] = linha.split('|');
  return { slug, ativo: ativo === 'true' };
}

function temaDoUsuario(alvo) {
  const linha = banco.consultar(`select coalesce(u.tema, '') || '|' || u.versao || '|' || coalesce(u.data_alteracao::text, '')
    from backoffice.usuario u where u.login = ${texto(alvo.login)} and u.login like ${PADROES_DE_TESTE['e2e.%']}`);
  const [tema, versao, alteracao] = linha.split('|');
  return { tema: tema || null, versao: Number(versao), alteracao: alteracao || null };
}

function produtoChamado(nome, categoriaDoProduto, estoque = 10) {
  const criado = banco.consultar(`insert into public.produto (nome, descricao, preco, estoque, ativo, categoria_id)
    select ${texto(nome)}, 'Produto criado pelo e2e', 49.90, ${Number(estoque)}, true, c.id
    from public.categoria c where c.id = ${id(categoriaDoProduto.id)} and ${texto(nome)} like ${PADROES_DE_TESTE['e2e %']}
    returning id`);
  return { id: id(criado), nome };
}

function produtoNoBanco(nome) {
  const [encontrado] = banco.consultarJson(`select p.nome, p.estoque, p.ativo, p.preco, c.nome as categoria,
      p.usuario_inclusao is not null as "incluidoNoBackoffice",
      p.usuario_alteracao is not null as "alteradoNoBackoffice"
    from public.produto p join public.categoria c on c.id = p.categoria_id
    where p.nome = ${texto(nome)}`);
  return encontrado || null;
}

function mudarProdutoPorOutraPessoa(alvo) {
  banco.consultar(`update public.produto set versao = versao + 1 where id = ${id(alvo.id)} and ${doTeste('e2e %', 'nome')}`);
}

function imagemDoProduto(nome) {
  const url = banco.consultar(`select coalesce(imagem_url, '') from public.produto where nome = ${texto(nome)}`);
  return url.substring(url.lastIndexOf('/') + 1);
}

function usuarioNoBanco(login) {
  const [encontrado] = banco.consultarJson(`select u.nome, u.ativo,
      coalesce(bool_and(p.administrador), false) as administrador
    from backoffice.usuario u
      left join backoffice.usuario_perfil up on up.id_usuario = u.id
      left join backoffice.perfil p on p.id = up.id_perfil
    where u.login = ${texto(login)}
    group by u.id`);
  return encontrado || null;
}

function perfilNoBanco(alvo) {
  const [encontrado] = banco.consultarJson(`select nome, administrador from backoffice.perfil where id = ${id(alvo.id)}`);
  return encontrado || null;
}

module.exports = {
  unico,
  perfil,
  perfilChamado,
  perfilInativo,
  perfilAdministrador,
  usuario,
  usuarioChamado,
  inativar,
  renomear,
  trocarPerfis,
  tornarAdministrador,
  usuarioNoBanco,
  categoria,
  inativarCategoria,
  categoriaNoBanco,
  temaDoUsuario,
  produtoChamado,
  produtoNoBanco,
  imagemDoProduto,
  mudarProdutoPorOutraPessoa,
  perfilNoBanco,
  SENHA: ambiente.admin.senha,
};
