-- Cria os schemas de auditoria do Hibernate Envers (auditoria para as tabelas de public e auditoria_backoffice para as de backoffice), a tabela de revisões com o login do usuário do painel e uma tabela _aud, com as colunas _mod, para cada tabela do projeto; versao e as colunas de senha não são auditadas.

create schema if not exists auditoria;

create schema if not exists auditoria_backoffice;

create sequence auditoria_backoffice.revinfo_seq start with 1 increment by 1;

create table auditoria_backoffice.revinfo (
    rev integer not null,
    data_hora timestamp not null,
    login varchar(60),
    constraint pk_revinfo primary key (rev)
);

create table auditoria.categoria_aud (
    id bigint not null,
    rev integer not null,
    revtype smallint,
    nome varchar(80),
    slug varchar(80),
    ativo boolean,
    data_inclusao timestamp with time zone,
    usuario_inclusao bigint,
    data_alteracao timestamp with time zone,
    usuario_alteracao bigint,
    nome_mod boolean,
    slug_mod boolean,
    ativo_mod boolean,
    data_inclusao_mod boolean,
    usuario_inclusao_mod boolean,
    data_alteracao_mod boolean,
    usuario_alteracao_mod boolean,
    constraint pk_categoria_aud primary key (id, rev),
    constraint fk_categoria_aud_revinfo foreign key (rev) references auditoria_backoffice.revinfo (rev)
);

create table auditoria.cliente_aud (
    id bigint not null,
    rev integer not null,
    revtype smallint,
    nome varchar(120),
    email varchar(254),
    criado_em timestamp with time zone,
    ativo boolean,
    motivo_bloqueio varchar(500),
    data_bloqueio timestamp with time zone,
    usuario_bloqueio bigint,
    nome_mod boolean,
    email_mod boolean,
    criado_em_mod boolean,
    ativo_mod boolean,
    motivo_bloqueio_mod boolean,
    data_bloqueio_mod boolean,
    usuario_bloqueio_mod boolean,
    constraint pk_cliente_aud primary key (id, rev),
    constraint fk_cliente_aud_revinfo foreign key (rev) references auditoria_backoffice.revinfo (rev)
);

create table auditoria.estilo_aud (
    id bigint not null,
    rev integer not null,
    revtype smallint,
    nome varchar(80),
    slug varchar(80),
    imagem_url varchar(500),
    ordem integer,
    ativo boolean,
    data_inclusao timestamp with time zone,
    usuario_inclusao bigint,
    data_alteracao timestamp with time zone,
    usuario_alteracao bigint,
    nome_mod boolean,
    slug_mod boolean,
    imagem_url_mod boolean,
    ordem_mod boolean,
    ativo_mod boolean,
    data_inclusao_mod boolean,
    usuario_inclusao_mod boolean,
    data_alteracao_mod boolean,
    usuario_alteracao_mod boolean,
    constraint pk_estilo_aud primary key (id, rev),
    constraint fk_estilo_aud_revinfo foreign key (rev) references auditoria_backoffice.revinfo (rev)
);

create table auditoria.produto_aud (
    id bigint not null,
    rev integer not null,
    revtype smallint,
    nome varchar(120),
    descricao varchar(2000),
    preco numeric(12, 2),
    preco_original numeric(12, 2),
    estoque integer,
    imagem_url varchar(500),
    ativo boolean,
    categoria_id bigint,
    nota numeric(2, 1),
    data_inclusao timestamp with time zone,
    usuario_inclusao bigint,
    data_alteracao timestamp with time zone,
    usuario_alteracao bigint,
    nome_mod boolean,
    descricao_mod boolean,
    preco_mod boolean,
    preco_original_mod boolean,
    estoque_mod boolean,
    imagem_url_mod boolean,
    ativo_mod boolean,
    categoria_mod boolean,
    nota_mod boolean,
    data_inclusao_mod boolean,
    usuario_inclusao_mod boolean,
    data_alteracao_mod boolean,
    usuario_alteracao_mod boolean,
    constraint pk_produto_aud primary key (id, rev),
    constraint fk_produto_aud_revinfo foreign key (rev) references auditoria_backoffice.revinfo (rev)
);

create table auditoria.secao_aud (
    id bigint not null,
    rev integer not null,
    revtype smallint,
    slug varchar(80),
    titulo varchar(120),
    tipo varchar(20),
    ordem integer,
    ativa boolean,
    data_inclusao timestamp with time zone,
    usuario_inclusao bigint,
    data_alteracao timestamp with time zone,
    usuario_alteracao bigint,
    slug_mod boolean,
    titulo_mod boolean,
    tipo_mod boolean,
    ordem_mod boolean,
    ativa_mod boolean,
    data_inclusao_mod boolean,
    usuario_inclusao_mod boolean,
    data_alteracao_mod boolean,
    usuario_alteracao_mod boolean,
    itens_mod boolean,
    constraint pk_secao_aud primary key (id, rev),
    constraint fk_secao_aud_revinfo foreign key (rev) references auditoria_backoffice.revinfo (rev)
);

create table auditoria.secao_produto_aud (
    id bigint not null,
    rev integer not null,
    revtype smallint,
    secao_id bigint,
    produto_id bigint,
    ordem integer,
    secao_mod boolean,
    produto_mod boolean,
    ordem_mod boolean,
    constraint pk_secao_produto_aud primary key (id, rev),
    constraint fk_secao_produto_aud_revinfo foreign key (rev) references auditoria_backoffice.revinfo (rev)
);

create table auditoria_backoffice.usuario_aud (
    id bigint not null,
    rev integer not null,
    revtype smallint,
    login varchar(60),
    nome varchar(120),
    ativo boolean,
    data_alteracao_senha timestamp with time zone,
    tema varchar(60),
    data_inclusao timestamp with time zone,
    usuario_inclusao bigint,
    data_alteracao timestamp with time zone,
    usuario_alteracao bigint,
    login_mod boolean,
    nome_mod boolean,
    ativo_mod boolean,
    data_alteracao_senha_mod boolean,
    tema_mod boolean,
    data_inclusao_mod boolean,
    usuario_inclusao_mod boolean,
    data_alteracao_mod boolean,
    usuario_alteracao_mod boolean,
    perfis_mod boolean,
    constraint pk_usuario_aud primary key (id, rev),
    constraint fk_usuario_aud_revinfo foreign key (rev) references auditoria_backoffice.revinfo (rev)
);

create table auditoria_backoffice.perfil_aud (
    id bigint not null,
    rev integer not null,
    revtype smallint,
    nome varchar(60),
    ativo boolean,
    administrador boolean,
    data_inclusao timestamp with time zone,
    usuario_inclusao bigint,
    data_alteracao timestamp with time zone,
    usuario_alteracao bigint,
    nome_mod boolean,
    ativo_mod boolean,
    administrador_mod boolean,
    data_inclusao_mod boolean,
    usuario_inclusao_mod boolean,
    data_alteracao_mod boolean,
    usuario_alteracao_mod boolean,
    permissoes_mod boolean,
    constraint pk_perfil_aud primary key (id, rev),
    constraint fk_perfil_aud_revinfo foreign key (rev) references auditoria_backoffice.revinfo (rev)
);

create table auditoria_backoffice.permissao_aud (
    id bigint not null,
    rev integer not null,
    revtype smallint,
    codigo varchar(60),
    nome varchar(120),
    id_permissao_pai bigint,
    ordem integer,
    codigo_mod boolean,
    nome_mod boolean,
    pai_mod boolean,
    ordem_mod boolean,
    constraint pk_permissao_aud primary key (id, rev),
    constraint fk_permissao_aud_revinfo foreign key (rev) references auditoria_backoffice.revinfo (rev)
);

create table auditoria_backoffice.usuario_perfil_aud (
    rev integer not null,
    revtype smallint,
    id_usuario bigint not null,
    id_perfil bigint not null,
    constraint pk_usuario_perfil_aud primary key (rev, id_usuario, id_perfil),
    constraint fk_usuario_perfil_aud_revinfo foreign key (rev) references auditoria_backoffice.revinfo (rev)
);

create table auditoria_backoffice.perfil_permissao_aud (
    rev integer not null,
    revtype smallint,
    id_perfil bigint not null,
    id_permissao bigint not null,
    constraint pk_perfil_permissao_aud primary key (rev, id_perfil, id_permissao),
    constraint fk_perfil_permissao_aud_revinfo foreign key (rev) references auditoria_backoffice.revinfo (rev)
);
