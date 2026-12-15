-- Apaga os usuários (login com prefixo e2e.) e os perfis (nome com prefixo "e2e ") criados pelos testes e2e, com os vínculos entre eles; nada fora desses prefixos é tocado.
BEGIN;

CREATE TEMP TABLE e2e_usuario ON COMMIT DROP AS
SELECT id FROM backoffice.usuario WHERE login LIKE 'e2e.%';

CREATE TEMP TABLE e2e_perfil ON COMMIT DROP AS
SELECT id FROM backoffice.perfil WHERE nome LIKE 'e2e %';

DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM backoffice.perfil p
        WHERE p.usuario_inclusao IN (SELECT id FROM e2e_usuario) AND p.id NOT IN (SELECT id FROM e2e_perfil)
    ) THEN
        RAISE EXCEPTION 'Há perfil fora do prefixo "e2e " incluído por usuário de teste; limpe-o à mão antes.';
    END IF;
END
$$;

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
