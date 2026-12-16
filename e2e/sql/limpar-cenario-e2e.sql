-- Apaga os clientes (e-mail e2e.*@teste.invalid), as seções da página inicial (título com prefixo "e2e ") com seus itens, os estilos (nome com prefixo "e2e "), os produtos e categorias (nome com prefixo "e2e "), os usuários (login com prefixo e2e.) e os perfis (nome com prefixo "e2e ") criados pelos testes e2e, com os vínculos entre eles; nada fora desses prefixos é apagado.
BEGIN;

CREATE TEMP TABLE e2e_usuario ON COMMIT DROP AS
SELECT id FROM backoffice.usuario WHERE login LIKE 'e2e.%';

CREATE TEMP TABLE e2e_perfil ON COMMIT DROP AS
SELECT id FROM backoffice.perfil WHERE nome LIKE 'e2e %';

CREATE TEMP TABLE e2e_produto ON COMMIT DROP AS
SELECT id FROM public.produto WHERE nome LIKE 'e2e %';

CREATE TEMP TABLE e2e_secao ON COMMIT DROP AS
SELECT id FROM public.secao WHERE titulo LIKE 'e2e %' AND slug LIKE 'e2e-%';

CREATE TEMP TABLE e2e_estilo ON COMMIT DROP AS
SELECT id FROM public.estilo WHERE nome LIKE 'e2e %' AND slug LIKE 'e2e-%';

DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM backoffice.perfil p
        WHERE p.usuario_inclusao IN (SELECT id FROM e2e_usuario) AND p.id NOT IN (SELECT id FROM e2e_perfil)
    ) THEN
        RAISE EXCEPTION 'Há perfil fora do prefixo "e2e " incluído por usuário de teste; limpe-o à mão antes.';
    END IF;
    IF EXISTS (
        SELECT 1 FROM public.produto p
        WHERE p.usuario_inclusao IN (SELECT id FROM e2e_usuario) AND p.id NOT IN (SELECT id FROM e2e_produto)
    ) THEN
        RAISE EXCEPTION 'Há produto fora do prefixo "e2e " incluído por usuário de teste; limpe-o à mão antes.';
    END IF;
    IF EXISTS (
        SELECT 1 FROM public.categoria c
        WHERE c.usuario_inclusao IN (SELECT id FROM e2e_usuario)
          AND NOT (c.nome LIKE 'e2e %' AND c.slug LIKE 'e2e-%')
    ) THEN
        RAISE EXCEPTION 'Há categoria fora do prefixo "e2e " incluída por usuário de teste; limpe-a à mão antes.';
    END IF;
    IF EXISTS (
        SELECT 1 FROM public.secao s
        WHERE s.usuario_inclusao IN (SELECT id FROM e2e_usuario) AND s.id NOT IN (SELECT id FROM e2e_secao)
    ) THEN
        RAISE EXCEPTION 'Há seção fora do prefixo "e2e " incluída por usuário de teste; limpe-a à mão antes.';
    END IF;
    IF EXISTS (
        SELECT 1 FROM public.estilo e
        WHERE e.usuario_inclusao IN (SELECT id FROM e2e_usuario) AND e.id NOT IN (SELECT id FROM e2e_estilo)
    ) THEN
        RAISE EXCEPTION 'Há estilo fora do prefixo "e2e " incluído por usuário de teste; limpe-o à mão antes.';
    END IF;
    IF EXISTS (
        SELECT 1 FROM public.cliente c
        WHERE c.usuario_bloqueio IN (SELECT id FROM e2e_usuario) AND c.email NOT LIKE 'e2e.%@teste.invalid'
    ) THEN
        RAISE EXCEPTION 'Há cliente fora do prefixo "e2e." bloqueado por usuário de teste; desbloqueie-o à mão antes.';
    END IF;
    IF EXISTS (
        SELECT 1 FROM public.secao_produto sp
        WHERE sp.produto_id IN (SELECT id FROM e2e_produto) AND sp.secao_id NOT IN (SELECT id FROM e2e_secao)
    ) THEN
        RAISE EXCEPTION 'Há produto e2e em seção da página inicial fora do prefixo "e2e "; limpe-o à mão antes.';
    END IF;
END
$$;

DELETE FROM public.cliente WHERE email LIKE 'e2e.%@teste.invalid';

DELETE FROM public.secao_produto WHERE secao_id IN (SELECT id FROM e2e_secao);

DELETE FROM public.secao WHERE id IN (SELECT id FROM e2e_secao);

DELETE FROM public.estilo WHERE id IN (SELECT id FROM e2e_estilo);

DELETE FROM public.produto WHERE id IN (SELECT id FROM e2e_produto);

DELETE FROM public.categoria c
WHERE c.nome LIKE 'e2e %'
  AND c.slug LIKE 'e2e-%'
  AND NOT EXISTS (SELECT 1 FROM public.produto p WHERE p.categoria_id = c.id);

UPDATE public.produto SET usuario_alteracao = NULL
WHERE usuario_alteracao IN (SELECT id FROM e2e_usuario);

UPDATE public.categoria SET usuario_alteracao = NULL
WHERE usuario_alteracao IN (SELECT id FROM e2e_usuario);

UPDATE public.secao SET usuario_alteracao = NULL
WHERE usuario_alteracao IN (SELECT id FROM e2e_usuario);

UPDATE public.estilo SET usuario_alteracao = NULL
WHERE usuario_alteracao IN (SELECT id FROM e2e_usuario);

DELETE FROM backoffice.usuario_perfil
WHERE id_usuario IN (SELECT id FROM e2e_usuario)
   OR id_perfil IN (SELECT id FROM e2e_perfil);

DELETE FROM backoffice.perfil WHERE id IN (SELECT id FROM e2e_perfil);

UPDATE backoffice.usuario SET usuario_alteracao = NULL
WHERE usuario_alteracao IN (SELECT id FROM e2e_usuario) AND id NOT IN (SELECT id FROM e2e_usuario);

UPDATE backoffice.perfil SET usuario_alteracao = NULL
WHERE usuario_alteracao IN (SELECT id FROM e2e_usuario);

DELETE FROM backoffice.usuario WHERE id IN (SELECT id FROM e2e_usuario);

COMMIT;
