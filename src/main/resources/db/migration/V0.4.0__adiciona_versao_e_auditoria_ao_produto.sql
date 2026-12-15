-- Adiciona ao produto a versão e as colunas de auditoria do backoffice, preenchendo as linhas que já existem.

alter table public.produto
    add column versao bigint not null default 0,
    add column data_inclusao timestamp with time zone not null default now(),
    add column usuario_inclusao bigint,
    add column data_alteracao timestamp with time zone,
    add column usuario_alteracao bigint,
    add constraint fk_produto_usuario_inclusao foreign key (usuario_inclusao) references backoffice.usuario (id),
    add constraint fk_produto_usuario_alteracao foreign key (usuario_alteracao) references backoffice.usuario (id);
