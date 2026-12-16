-- Adiciona ao cliente a situação e os dados do bloqueio feito no backoffice (motivo, data e operador; clientes existentes ficam ativos) e cria a permissão de bloquear e desbloquear clientes.

alter table public.cliente
    add column ativo boolean not null default true,
    add column motivo_bloqueio varchar(500),
    add column data_bloqueio timestamp with time zone,
    add column usuario_bloqueio bigint,
    add constraint fk_cliente_usuario_bloqueio foreign key (usuario_bloqueio) references backoffice.usuario (id);

insert into backoffice.permissao (codigo, nome, id_permissao_pai, ordem)
select item.codigo, item.nome, grupo.id, item.ordem
from (values
    ('CLIENTE_BLOQUEAR', 'Bloquear e desbloquear cliente', 'CLIENTES', 2)
) as item (codigo, nome, grupo, ordem)
join backoffice.permissao grupo on grupo.codigo = item.grupo;
