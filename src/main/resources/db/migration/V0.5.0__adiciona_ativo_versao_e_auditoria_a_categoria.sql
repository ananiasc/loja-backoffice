-- Adiciona à categoria a situação, a versão e as colunas de auditoria do backoffice (linhas existentes ficam ativas) e cria as permissões do cadastro de categorias.

alter table public.categoria
    add column ativo boolean not null default true,
    add column versao bigint not null default 0,
    add column data_inclusao timestamp with time zone not null default now(),
    add column usuario_inclusao bigint,
    add column data_alteracao timestamp with time zone,
    add column usuario_alteracao bigint,
    add constraint fk_categoria_usuario_inclusao foreign key (usuario_inclusao) references backoffice.usuario (id),
    add constraint fk_categoria_usuario_alteracao foreign key (usuario_alteracao) references backoffice.usuario (id);

update backoffice.permissao
set ordem = ordem + 1
where id_permissao_pai is null
  and ordem >= 3;

insert into backoffice.permissao (codigo, nome, ordem) values
    ('CATEGORIAS', 'Categorias', 3);

insert into backoffice.permissao (codigo, nome, id_permissao_pai, ordem)
select item.codigo, item.nome, grupo.id, item.ordem
from (values
    ('CATEGORIA_VISUALIZAR', 'Listar e ver categorias', 'CATEGORIAS', 1),
    ('CATEGORIA_INCLUIR', 'Incluir categoria', 'CATEGORIAS', 2),
    ('CATEGORIA_ALTERAR', 'Alterar categoria', 'CATEGORIAS', 3),
    ('CATEGORIA_EXCLUIR', 'Excluir categoria', 'CATEGORIAS', 4)
) as item (codigo, nome, grupo, ordem)
join backoffice.permissao grupo on grupo.codigo = item.grupo;
