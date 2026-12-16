-- Cria um perfil de teste (nome em :nome, prefixo "e2e ") com as permissões em :codigos (separadas por vírgula, só folhas) e devolve o id.
WITH novo AS (
    INSERT INTO backoffice.perfil (nome, ativo, administrador)
    SELECT :'nome', :'ativo'::boolean, false
    WHERE :'nome' LIKE 'e2e %'
    RETURNING id
),
permissoes AS (
    INSERT INTO backoffice.perfil_permissao (id_perfil, id_permissao)
    SELECT novo.id, p.id
    FROM novo
        CROSS JOIN backoffice.permissao p
    WHERE p.id_permissao_pai IS NOT NULL
      AND p.codigo = ANY (string_to_array(NULLIF(:'codigos', ''), ','))
    RETURNING id_perfil
)
SELECT id FROM novo;
