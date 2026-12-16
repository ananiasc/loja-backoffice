-- Cria o grupo de permissões de clientes com a permissão de consultar os clientes da loja; a tabela public.cliente não muda.

update backoffice.permissao
set ordem = ordem + 1
where id_permissao_pai is null
  and ordem >= 6;

insert into backoffice.permissao (codigo, nome, ordem) values
    ('CLIENTES', 'Clientes', 6);

insert into backoffice.permissao (codigo, nome, id_permissao_pai, ordem)
select item.codigo, item.nome, grupo.id, item.ordem
from (values
    ('CLIENTE_VISUALIZAR', 'Listar e ver clientes', 'CLIENTES', 1)
) as item (codigo, nome, grupo, ordem)
join backoffice.permissao grupo on grupo.codigo = item.grupo;
