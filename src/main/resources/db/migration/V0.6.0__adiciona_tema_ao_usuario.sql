-- Guarda o tema da Aparência escolhido por cada usuário do backoffice; nulo significa o tema padrão.

alter table backoffice.usuario
    add column tema varchar(60);
