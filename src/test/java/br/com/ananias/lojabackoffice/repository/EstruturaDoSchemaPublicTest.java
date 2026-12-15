package br.com.ananias.lojabackoffice.repository;

import br.com.ananias.lojabackoffice.TesteDeIntegracao;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.jdbc.core.JdbcTemplate;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

@TesteDeIntegracao
class EstruturaDoSchemaPublicTest {

    private static final Map<String, List<String>> COLUNAS_DO_BACKEND = Map.of(
            "cliente", List.of(
                    "id bigint NO", "nome character varying(120) NO", "email character varying(254) NO",
                    "senha_hash character varying(100) NO", "criado_em timestamp with time zone NO"),
            "categoria", List.of(
                    "id bigint NO", "nome character varying(80) NO", "slug character varying(80) NO"),
            "produto", List.of(
                    "id bigint NO", "nome character varying(120) NO", "descricao character varying(2000) NO",
                    "preco numeric(12,2) NO", "estoque integer NO", "imagem_url character varying(500) YES",
                    "ativo boolean NO", "categoria_id bigint NO", "preco_original numeric(12,2) YES",
                    "nota numeric(2,1) NO"),
            "secao", List.of(
                    "id bigint NO", "slug character varying(80) NO", "titulo character varying(120) NO",
                    "tipo character varying(20) NO", "ordem integer NO", "ativa boolean NO"),
            "secao_produto", List.of(
                    "id bigint NO", "secao_id bigint NO", "produto_id bigint NO", "ordem integer NO"),
            "estilo", List.of(
                    "id bigint NO", "nome character varying(80) NO", "slug character varying(80) NO",
                    "imagem_url character varying(500) YES", "ordem integer NO"));

    private static final Pattern NOME_DA_MIGRACAO = Pattern.compile("V0\\.\\d+\\.\\d+__[a-z0-9_]+\\.sql");

    private static final String COLUNAS = """
            select c.table_name,
                   c.column_name || ' ' || format_type(a.atttypid, a.atttypmod) || ' ' || c.is_nullable
            from information_schema.columns c
            join pg_attribute a on a.attrelid = ('public.' || c.table_name)::regclass and a.attname = c.column_name
            where c.table_schema = 'public'
            order by c.table_name, c.ordinal_position
            """;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void tabelasDoBackendEstaoEmPublicComAsColunasQueEleMapeia() {
        Map<String, List<String>> encontradas = jdbc.query(COLUNAS,
                        (linha, numero) -> Map.entry(linha.getString(1), linha.getString(2)))
                .stream()
                .collect(Collectors.groupingBy(Map.Entry::getKey,
                        Collectors.mapping(Map.Entry::getValue, Collectors.toList())));

        assertThat(encontradas).containsOnlyKeys(COLUNAS_DO_BACKEND.keySet());
        COLUNAS_DO_BACKEND.forEach((tabela, colunas) ->
                assertThat(encontradas.get(tabela)).as(tabela).containsExactlyInAnyOrderElementsOf(colunas));
    }

    @Test
    void historicoDoFlywayEUmSoNoSchemaBackoffice() {
        List<String> versoes = jdbc.queryForList(
                "select version || '__' || description from backoffice.flyway_schema_history"
                        + " where success and version is not null order by installed_rank", String.class);
        Integer historicosEmPublic = jdbc.queryForObject(
                "select count(*) from information_schema.tables"
                        + " where table_schema = 'public' and table_name = 'flyway_schema_history'", Integer.class);

        assertThat(versoes).containsExactly("0.1.0__cria cliente e catalogo", "0.2.0__cria estrutura da homepage",
                "0.3.0__cria usuarios perfis e permissoes");
        assertThat(historicosEmPublic).isZero();
    }

    @Test
    void migracoesSeguemAVersao0xyEmSnakeCase() throws IOException {
        Resource[] migracoes = new PathMatchingResourcePatternResolver().getResources("classpath:db/migration/*");
        List<String> nomes = Arrays.stream(migracoes).map(Resource::getFilename).toList();

        assertThat(nomes).isNotEmpty().allMatch(nome -> NOME_DA_MIGRACAO.matcher(nome).matches());
    }
}
