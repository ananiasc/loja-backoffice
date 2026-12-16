-- Adiciona ao estilo a situação, a versão e as colunas de auditoria do backoffice (linhas existentes ficam ativas) e cria as permissões do cadastro de estilos.

alter table public.estilo
    add column ativo boolean not null default true,
    add column versao bigint not null default 0,
    add column data_inclusao timestamp with time zone not null default now(),
    add column usuario_inclusao bigint,
    add column data_alteracao timestamp with time zone,
    add column usuario_alteracao bigint,
    add constraint fk_estilo_usuario_inclusao foreign key (usuario_inclusao) references backoffice.usuario (id),
    add constraint fk_estilo_usuario_alteracao foreign key (usuario_alteracao) references backoffice.usuario (id);

update backoffice.permissao
set ordem = ordem + 1
where id_permissao_pai is null
  and ordem >= 5;

insert into backoffice.permissao (codigo, nome, ordem) values
    ('ESTILOS', 'Estilos', 5);

insert into backoffice.permissao (codigo, nome, id_permissao_pai, ordem)
select item.codigo, item.nome, grupo.id, item.ordem
from (values
    ('ESTILO_VISUALIZAR', 'Listar e ver estilos', 'ESTILOS', 1),
    ('ESTILO_INCLUIR', 'Incluir estilo', 'ESTILOS', 2),
    ('ESTILO_ALTERAR', 'Alterar estilo', 'ESTILOS', 3),
    ('ESTILO_EXCLUIR', 'Excluir estilo', 'ESTILOS', 4)
) as item (codigo, nome, grupo, ordem)
join backoffice.permissao grupo on grupo.codigo = item.grupo;
