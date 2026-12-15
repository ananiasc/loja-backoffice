-- Cria um usuário de teste (login em :login, prefixo e2e.) com a mesma senha do administrador em :admin e os perfis em :perfis (ids separados por vírgula) e devolve o id.
WITH novo AS (
    INSERT INTO backoffice.usuario (login, nome, senha, ativo)
    SELECT :'login', 'Nome ' || :'login', a.senha, true
    FROM backoffice.usuario a
    WHERE a.login = :'admin'
      AND :'login' LIKE 'e2e.%'
    RETURNING id
),
vinculos AS (
    INSERT INTO backoffice.usuario_perfil (id_usuario, id_perfil)
    SELECT novo.id, perfil.id
    FROM novo
        CROSS JOIN backoffice.perfil perfil
    WHERE perfil.id = ANY (string_to_array(:'perfis', ',')::bigint[])
    RETURNING id_usuario
)
SELECT id FROM novo;
