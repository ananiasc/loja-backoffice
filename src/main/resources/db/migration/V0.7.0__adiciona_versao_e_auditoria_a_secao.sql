-- Adiciona à seção da página inicial a versão e as colunas de auditoria do backoffice, garante no banco uma única seção de estilos e uma de avaliações e cria as permissões do cadastro de seções.

alter table public.secao
    add column versao bigint not null default 0,
    add column data_inclusao timestamp with time zone not null default now(),
    add column usuario_inclusao bigint,
    add column data_alteracao timestamp with time zone,
    add column usuario_alteracao bigint,
    add constraint fk_secao_usuario_inclusao foreign key (usuario_inclusao) references backoffice.usuario (id),
    add constraint fk_secao_usuario_alteracao foreign key (usuario_alteracao) references backoffice.usuario (id);

create unique index uk_secao_tipo_unico on public.secao (tipo) where tipo in ('ESTILOS', 'AVALIACOES');

update backoffice.permissao
set ordem = ordem + 1
where id_permissao_pai is null
  and ordem >= 4;

insert into backoffice.permissao (codigo, nome, ordem) values
    ('SECOES', 'Seções da página inicial', 4);

insert into backoffice.permissao (codigo, nome, id_permissao_pai, ordem)
select item.codigo, item.nome, grupo.id, item.ordem
from (values
    ('SECAO_VISUALIZAR', 'Listar e ver seções', 'SECOES', 1),
    ('SECAO_INCLUIR', 'Incluir seção', 'SECOES', 2),
    ('SECAO_ALTERAR', 'Alterar seção', 'SECOES', 3),
    ('SECAO_EXCLUIR', 'Excluir seção', 'SECOES', 4)
) as item (codigo, nome, grupo, ordem)
join backoffice.permissao grupo on grupo.codigo = item.grupo;
