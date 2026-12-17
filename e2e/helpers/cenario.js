const path = require('path');
const crypto = require('crypto');
const ambiente = require('./ambiente');
const banco = require('./banco');

const CODIGOS = [
  'INICIO_VISUALIZAR', 'APARENCIA_ALTERAR',
  'PRODUTO_VISUALIZAR', 'PRODUTO_INCLUIR', 'PRODUTO_ALTERAR', 'PRODUTO_EXCLUIR',
  'CATEGORIA_VISUALIZAR', 'CATEGORIA_INCLUIR', 'CATEGORIA_ALTERAR', 'CATEGORIA_EXCLUIR',
  'SECAO_VISUALIZAR', 'SECAO_INCLUIR', 'SECAO_ALTERAR', 'SECAO_EXCLUIR',
  'ESTILO_VISUALIZAR', 'ESTILO_INCLUIR', 'ESTILO_ALTERAR', 'ESTILO_EXCLUIR',
  'CLIENTE_VISUALIZAR', 'CLIENTE_BLOQUEAR',
  'USUARIO_VISUALIZAR', 'USUARIO_INCLUIR', 'USUARIO_ALTERAR', 'USUARIO_EXCLUIR',
  'PERFIL_VISUALIZAR', 'PERFIL_INCLUIR', 'PERFIL_ALTERAR', 'PERFIL_EXCLUIR',
  'SESSAO_VISUALIZAR', 'SESSAO_ENCERRAR', 'MONITORAMENTO_VISUALIZAR',
];

const PADROES_DE_TESTE = { 'e2e.%': "'e2e.%'", 'e2e %': "'e2e %'", 'e2e.%@teste.invalid': "'e2e.%@teste.invalid'" };

const HASH_DO_CLIENTE_E2E = '$2a$10$e2eHashQueNuncaApareceNaTela';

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

function secaoComProdutos(...produtos) {
  const titulo = unico('e2e secao ');
  const slug = titulo.replace(/ /g, '-');
  const criada = id(banco.consultar(`insert into public.secao (slug, titulo, tipo, ordem, ativa)
    values (${texto(slug)}, ${texto(titulo)}, 'PRODUTOS', 900, true) returning id`));
  produtos.forEach((produto, indice) => {
    banco.consultar(`insert into public.secao_produto (secao_id, produto_id, ordem)
      select ${criada}, p.id, ${indice + 1} from public.produto p
      where p.id = ${id(produto.id)} and ${doTeste('e2e %', 'p.nome')}`);
  });
  return { id: criada, titulo, slug };
}

function secaoNoBanco(titulo) {
  const [encontrada] = banco.consultarJson(`select s.slug, s.tipo, s.ordem, s.ativa,
      s.usuario_inclusao is not null as "incluidaNoBackoffice",
      coalesce((select json_agg(p.nome order by sp.ordem) from public.secao_produto sp
        join public.produto p on p.id = sp.produto_id where sp.secao_id = s.id), '[]'::json) as produtos,
      coalesce((select json_agg(sp.ordem order by sp.ordem) from public.secao_produto sp
        where sp.secao_id = s.id), '[]'::json) as ordens
    from public.secao s
    where s.titulo = ${texto(titulo)} and ${doTeste('e2e %', 's.titulo')}`);
  return encontrada || null;
}

function secoesDosProdutos(...produtos) {
  const ids = produtos.map((produto) => id(produto.id)).join(',');
  return Number(banco.consultar(`select count(*) from public.secao_produto sp where sp.produto_id in (${ids})`));
}

function estiloNoBanco(nome) {
  const [encontrado] = banco.consultarJson(`select e.slug, e.ordem, e.ativo,
      regexp_replace(coalesce(e.imagem_url, ''), '^.*/', '') as imagem,
      e.usuario_inclusao is not null as "incluidoNoBackoffice"
    from public.estilo e
    where e.nome = ${texto(nome)} and ${doTeste('e2e %', 'e.nome')}`);
  return encontrado || null;
}

function cliente(nome) {
  const marca = crypto.randomUUID().slice(0, 8);
  const email = `e2e.${marca}@teste.invalid`;
  const criado = banco.consultar(`insert into public.cliente (nome, email, senha_hash, criado_em)
    values (${texto(nome)}, ${texto(email)}, '${HASH_DO_CLIENTE_E2E}', timestamptz '2026-12-15 10:30:00-03')
    returning id`);
  return { id: id(criado), nome, email };
}

function bloqueioDoCliente(alvo) {
  const [linha] = banco.consultarJson(`select c.ativo, c.motivo_bloqueio as motivo, c.data_bloqueio is not null as datado,
      u.login as operador, c.nome, c.email, c.senha_hash as "senhaHash"
    from public.cliente c left join backoffice.usuario u on u.id = c.usuario_bloqueio
    where c.id = ${id(alvo.id)}`);
  return linha;
}

function bloquearCliente(alvo) {
  banco.consultar(`update public.cliente set ativo = false, motivo_bloqueio = 'e2e bloqueio pelo cenário', data_bloqueio = now()
    where id = ${id(alvo.id)} and ${doTeste('e2e.%@teste.invalid', 'email')}`);
  return alvo;
}

function clientesDeTeste() {
  return Number(banco.consultar(`select count(*) from public.cliente where ${doTeste('e2e.%@teste.invalid', 'email')}`));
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

function inativarProduto(alvo) {
  banco.consultar(`update public.produto set ativo = false, versao = versao + 1 where id = ${id(alvo.id)} and ${doTeste('e2e %', 'nome')}`);
}

function mudarProdutoPorOutraPessoa(alvo) {
  banco.consultar(`update public.produto set versao = versao + 1 where id = ${id(alvo.id)} and ${doTeste('e2e %', 'nome')}`);
}

function imagemDoProduto(nome) {
  const url = banco.consultar(`select coalesce(imagem_url, '') from public.produto where nome = ${texto(nome)}`);
  return url.substring(url.lastIndexOf('/') + 1);
}

function auditoriaDoProduto(nome) {
  return banco.consultarJson(`select a.rev, a.revtype, r.login, a.nome, a.preco,
      a.nome_mod, a.descricao_mod, a.preco_mod, a.preco_original_mod, a.estoque_mod, a.imagem_url_mod,
      a.ativo_mod, a.categoria_mod, a.nota_mod, a.data_inclusao_mod, a.usuario_inclusao_mod,
      a.data_alteracao_mod, a.usuario_alteracao_mod
    from auditoria.produto_aud a
      join auditoria_backoffice.revinfo r on r.rev = a.rev
      join public.produto p on p.id = a.id
    where p.nome = ${texto(nome)} and p.nome like ${PADROES_DE_TESTE['e2e %']}
    order by a.rev`);
}

function auditoriaDoCliente(alvo) {
  return banco.consultarJson(`select a.revtype, r.login, a.nome, a.email, a.ativo, a.motivo_bloqueio as motivo,
      a.nome_mod, a.email_mod, a.ativo_mod, a.motivo_bloqueio_mod
    from auditoria.cliente_aud a
      join auditoria_backoffice.revinfo r on r.rev = a.rev
    where a.id = ${id(alvo.id)} and a.email like ${PADROES_DE_TESTE['e2e.%@teste.invalid']}
    order by a.rev`);
}

function auditoriaDoTema(alvo) {
  return banco.consultarJson(`select a.revtype, r.login, a.tema, a.tema_mod, a.nome_mod, a.ativo_mod, a.perfis_mod
    from auditoria_backoffice.usuario_aud a
      join auditoria_backoffice.revinfo r on r.rev = a.rev
    where a.login = ${texto(alvo.login)} and a.login like ${PADROES_DE_TESTE['e2e.%']}
    order by a.rev`);
}

function auditoriaDaCategoria(nome) {
  return banco.consultarJson(`select a.rev, a.revtype, r.login, a.nome, a.nome_mod, a.slug_mod, a.ativo_mod
    from auditoria.categoria_aud a
      join auditoria_backoffice.revinfo r on r.rev = a.rev
      join public.categoria c on c.id = a.id
    where c.nome = ${texto(nome)} and c.nome like ${PADROES_DE_TESTE['e2e %']}
    order by a.rev`);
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
  auditoriaDoProduto,
  auditoriaDaCategoria,
  auditoriaDoCliente,
  auditoriaDoTema,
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
  secaoComProdutos,
  estiloNoBanco,
  cliente,
  clientesDeTeste,
  bloqueioDoCliente,
  bloquearCliente,
  HASH_DO_CLIENTE_E2E,
  secaoNoBanco,
  secoesDosProdutos,
  produtoChamado,
  produtoNoBanco,
  imagemDoProduto,
  mudarProdutoPorOutraPessoa,
  inativarProduto,
  perfilNoBanco,
  SENHA: ambiente.admin.senha,
};
