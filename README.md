# loja-backoffice

Painel administrativo da loja, com login de verdade, perfis, permissões e controle de acesso por tela. Usa:

- Java 21
- Spring Boot 4.2.0, Spring Security 7.2
- JoinFaces 6.2.0
- PrimeFaces 16.0.4 (temas do `primefaces-themes`)
- PostgreSQL, com Flyway dono das migrações de todo o banco (schemas `public` e `backoffice`)

## Banco

O painel usa o mesmo banco e as mesmas credenciais do `loja-backend`.

**O backoffice é o dono das migrações de todo o banco.** O `loja-backend` não tem Flyway: ele só lê e grava nas
tabelas criadas aqui, com `ddl-auto: validate`.

- Há um histórico de Flyway só, em `backoffice.flyway_schema_history`, que cobre os schemas `backoffice` e `public`
  (`spring.flyway.schemas: backoffice,public`, `default-schema: backoffice`).
- As tabelas da loja (cliente, catálogo e Homepage) ficam em `public` e aparecem qualificadas no SQL (`public.produto`).
  O backoffice lê e grava `public.produto` (cadastro de produtos) e só lê `public.categoria`; o backend só lê.
  As do painel (usuário, perfil e permissão) ficam em `backoffice`, o schema padrão.
- As migrações ficam em `src/main/resources/db/migration`, no formato `V0.x.y__descricao_snake_case.sql`:
  - `V0.1.0__cria_cliente_e_catalogo.sql`: `public.cliente`, `public.categoria` e `public.produto`;
  - `V0.2.0__cria_estrutura_da_homepage.sql`: `public.secao`, `public.secao_produto`, `public.estilo` e as colunas novas de produto;
  - `V0.3.0__cria_usuarios_perfis_e_permissoes.sql`: as tabelas do painel em `backoffice`, o perfil Administrador e as permissões.
  - `V0.4.0__adiciona_versao_e_auditoria_ao_produto.sql`: `versao` e auditoria (`data_inclusao`, `usuario_inclusao`, `data_alteracao`, `usuario_alteracao`) em `public.produto`.
- Versão das migrações até o lançamento da 1.0.0: `0.x.y`. Evolução do banco (tabela, coluna, índice, dado novo de
  estrutura) sobe o `x` e zera o `y` (depois da `0.4.0` vem a `0.5.0`); correção de bug no banco sobe o `y` (`0.4.1`).
- Para mudar a estrutura do banco, crie uma migração nova aqui, com a versão seguinte. Nunca edite uma migração já aplicada.
  Quando a mudança vier do backend (tabela ou coluna nova em `public`), ela é pedida pelo orquestrador e feita aqui; o
  backend só ajusta as entidades depois.

## Variáveis de ambiente

| variável | uso |
|---|---|
| `LOJA_DB_URL` | URL JDBC do banco (ex.: `jdbc:postgresql://localhost:5432/loja`) |
| `LOJA_DB_USUARIO` | usuário do banco |
| `LOJA_DB_SENHA` | senha do banco |
| `LOJA_BO_ADMIN_LOGIN` | login do primeiro administrador |
| `LOJA_BO_ADMIN_SENHA` | senha do primeiro administrador (mínimo de 8 caracteres, com letra e número) |
| `LOJA_BO_COOKIE_SEGURO` | `true` (padrão) marca o cookie da sessão como `Secure`; use `false` só localmente, sem HTTPS |
| `LOJA_IMAGENS_ENDPOINT` | endereço do RustFS (S3) onde ficam as imagens dos produtos, o mesmo do backend |
| `LOJA_IMAGENS_BUCKET` | bucket das imagens |
| `LOJA_IMAGENS_CHAVE_ACESSO` / `LOJA_IMAGENS_CHAVE_SECRETA` | credenciais do RustFS |

As imagens de produto (AVIF, WebP, PNG ou JPEG, até 5 MB, tipo conferido pelo conteúdo) vão ao bucket só ao salvar,
com nome novo `<nome-do-produto-em-slug>-<8 caracteres>.<ext>`; a coluna `public.produto.imagem_url` guarda
`<endpoint>/<bucket>/<nome>`, o formato que o backend lê. O arquivo anterior não é apagado.

Nenhum segredo fica no `application.yml` nem no git. Arquivos `.env` estão no `.gitignore`.

### Primeiro administrador

Na subida, se a tabela `usuario` estiver vazia, o painel cria o usuário `LOJA_BO_ADMIN_LOGIN` com a senha
`LOJA_BO_ADMIN_SENHA` (BCrypt custo 12), ligado ao perfil `Administrador`. Se já houver usuário, as duas variáveis são
ignoradas. Se a senha não atender à regra, a aplicação não sobe e diz o motivo. Depois do primeiro acesso, troque a
senha em **Alterar senha**.

## Executar

```bash
export LOJA_DB_URL=jdbc:postgresql://localhost:5432/loja
export LOJA_DB_USUARIO=...
export LOJA_DB_SENHA=...
export LOJA_BO_ADMIN_LOGIN=admin
export LOJA_BO_ADMIN_SENHA=...
export LOJA_BO_COOKIE_SEGURO=false
./mvnw spring-boot:run
```

Acesse http://localhost:8080 (o backend usa a 8081 e o site a 4200).

## Acesso

- Cada usuário tem um ou mais perfis. Cada perfil tem permissões, agrupadas por área (Painel, Produtos, Usuários,
  Perfis, Administração). Perfil com **Administrador** marcado passa em todas.
- O mapa de telas e permissões fica em `security/Pagina.java`. Toda URL fora dele é negada.
- A página de um cadastro exige a permissão de visualizar. Visualizar, incluir, alterar, salvar e excluir são ações
  ajax na própria página, e cada uma confere no serviço a sua permissão e a concessão sobre o registro, mesmo que o
  botão esteja oculto ou o POST seja forjado. O registro é sempre recarregado pelo id no servidor.
- Quem não é administrador só vê, concede, altera e exclui usuários e perfis que não passam das suas permissões.
- Sempre sobra ao menos um usuário administrador ativo.
- Trocar a senha, inativar o usuário ou mudar os perfis e as permissões dele encerra as sessões abertas.

## Telas

- `login.xhtml`, `acessoNegado.xhtml`, `paginaDeErro.xhtml`
- `app/inicio.xhtml`, `app/aparencia.xhtml`, `app/alterarSenha.xhtml`
- `app/produtos.xhtml`, `app/usuarios.xhtml`, `app/perfis.xhtml`: listagem com os modais de visualizar, incluir e
  alterar
- `app/administracao/usuariosLogados.xhtml`: usuários logados, com a opção de encerrar a sessão

Os moldes ficam em `template/` (`templatePaginaBackoffice.xhtml` para as páginas e `templateModalBackoffice.xhtml`
para os modais), e os modais de cada cadastro em `fragmentos/`. Nenhuma das duas pastas abre pela URL. O estilo e o
script do painel ficam em `resources/app/backoffice.css` e `backoffice.js`.

O nome de cada arquivo diz de qual componente ele é e é único no projeto; a pasta não conta como parte do nome.

### Fragmentos

- `template/templateModalBackoffice.xhtml`: molde comum dos modais, com cabeçalho, mensagens, corpo e rodapé (Salvar e Cancelar, ou
  só Fechar). Parâmetros: `nome` (id e `widgetVar` do diálogo; o formulário fica em `<nome>Form`), `titulo`,
  `largura` (opcional), `bean` e `acao` (o método de salvar; sem eles o modal é só de leitura) e `atualizar` (o que
  atualizar quando salvar der certo, em geral `:lista:tabela`).
- `fragmentos/<coisa>/visualizar<Coisa>Modal.xhtml` e `fragmentos/<coisa>/cadastro<Coisa>Modal.xhtml`: só os campos, dentro de
  `ui:decorate template="/template/templateModalBackoffice.xhtml"`. O mesmo formulário serve para incluir e alterar. O `nome` do modal
  é o próprio nome do arquivo (`visualizarUsuarioModal`, `cadastroUsuarioModal`), e o formulário fica em
  `cadastroUsuarioModalForm`.

### Como criar um cadastro novo

1. Permissões `<COISA>_VISUALIZAR`, `_INCLUIR`, `_ALTERAR` e `_EXCLUIR` numa migração nova e em
   `model/CodigoPermissao`.
2. Service com `listar`, `detalhar(id)`, `paraIncluir()`, `paraAlterar(id)`, `incluir`, `alterar` e `excluir(id)`.
   Cada método começa com `acesso.exigir(...)` da sua permissão e recarrega o registro pelo id; `alterar` usa o
   registro carregado, confere a versão (`@Version`) e só então os dados.
3. Um bean `@ViewScoped` por página, com o nome da página (`app/produtos.xhtml` → `controller/ProdutosBean`), com
   a lista, `selecionado` (visualizar) e `form` (incluir e alterar). Ações recebem a linha da tabela e chamam o service pelo id; erro de negócio ao salvar vai
   para `Mensagens.erroNoModal`, para o modal continuar aberto.
4. `fragmentos/<coisa>/visualizar<Coisa>Modal.xhtml` e `fragmentos/<coisa>/cadastro<Coisa>Modal.xhtml` com os campos,
   usando o molde, e com `ui:param name="nome"` igual ao nome do arquivo.
5. `app/<coisas>.xhtml` com a tabela, os botões (cada um com `rendered` pela permissão), `update` para o diálogo e
   `oncomplete="if (!args.validationFailed) PF('cadastro<Coisa>Modal').show()"`, e o `ui:include` dos dois fragmentos.
6. Entrada em `security/Pagina` (exigindo `_VISUALIZAR`), item no menu de
   `template/templatePaginaBackoffice.xhtml` e, se for o caso, em `Pagina.ORDEM_DE_ENTRADA`.
7. Testes: o service recusando cada ação sem a permissão e sem a concessão, e a página negada sem `_VISUALIZAR`.

## Pacotes

Pacotes são camadas, com nome em inglês; classes, métodos e campos em português, como no `loja-backend`:
`config`, `controller` (beans JSF), `dto`, `exception`, `model`, `repository`, `service`, `security` (e
`security/login`) e `util`. Nos testes Java, as entidades em memória dos testes de service ficam em `support`. Os testes de tela não são Java: ficam na pasta `e2e/` na raiz do projeto.

## Monitoramento

`/actuator/health` responde só o status para todos; os detalhes e os demais endpoints exigem a permissão
`MONITORAMENTO_VISUALIZAR`.

## Testar

```bash
./mvnw test
```

Roda os testes de service e de regra (senha, formato de login, tentativas, conferência de senha, specifications)
com Mockito: repositories, `SessionRegistry` e demais dependências mockados, sem Spring e sem banco. `Acesso`,
`Concessao` e o `Validator` são os reais, porque são a regra de permissão e de validação que o teste confere.

Não há teste de banco, de migração nem de repository, e XHTML não tem teste próprio nem por HTTP simulando a página:
tela se testa só com Playwright, na pasta `e2e/` da raiz do projeto.

### Testes de tela (E2E)

Ficam em `e2e/`, na raiz do projeto, ao lado de `src/` e do `pom.xml`: um projeto Node com `@playwright/test`, fora do
Maven (`./mvnw verify` não roda E2E). A cada rodada o `global-setup` encerra o processo java que estiver na porta de
`E2E_BASE_URL`, sobe a aplicação com `./mvnw spring-boot:run` nessa porta, apontando para o banco do `.env`, e limpa os
usuários (`e2e.`), perfis, produtos e categorias (`e2e `) de teste e as imagens `e2e-` do bucket; o `global-teardown`
limpa de novo (banco e bucket), falha se sobrar imagem `e2e-` e derruba a aplicação.

**Pré-requisitos:** Node 20 ou mais novo, `psql` no `PATH`, um PostgreSQL acessível e a porta de `E2E_BASE_URL` livre
ou ocupada só por uma instância java do backoffice que possa ser encerrada.

1. Crie `e2e/.env` a partir de `e2e/.env.example`:

   | variável | para quê |
   |---|---|
   | `E2E_BASE_URL` | endereço onde o e2e sobe a aplicação (ex.: `http://localhost:8090`) |
   | `E2E_ADMIN_LOGIN` / `E2E_ADMIN_SENHA` | administrador que já existe no banco (ou que a aplicação cria, se o banco estiver vazio); os usuários de teste recebem a mesma senha |
   | `E2E_DB_HOST`, `E2E_DB_PORT`, `E2E_DB_NOME`, `E2E_DB_USUARIO`, `E2E_DB_SENHA` | banco usado pela aplicação e pelos scripts de `e2e/sql/` |
   | `E2E_IMAGENS_ENDPOINT`, `E2E_IMAGENS_BUCKET`, `E2E_IMAGENS_CHAVE_ACESSO`, `E2E_IMAGENS_CHAVE_SECRETA` | RustFS passado à aplicação como `LOJA_IMAGENS_*` e usado pelo e2e para apagar as imagens `e2e-` |
   | `E2E_APP_TIMEOUT_SEGUNDOS` | quanto esperar a aplicação subir (padrão 240) |

   O `.env.example` aponta para o banco local (`loja`, 5432). O e2e grava e apaga só usuários, perfis, produtos e
   categorias com prefixo `e2e`; produto `e2e` em seção da página inicial faz a limpeza parar com erro, sem apagar nada.

2. Instale e rode:

   ```bash
   cd e2e
   npm install
   npm run install:browsers
   npm test
   ```

3. Relatório HTML da última rodada: `npm run relatorio` (fica em `e2e/relatorio/html`). Falhas guardam screenshot e
   trace em `e2e/test-results/`; o log da aplicação fica em `e2e/evidencias/aplicacao.log`.

Os specs ficam em `e2e/tests/`, numerados:

- `01-login.spec.js`: sem login toda página vai para o login, mensagem única para senha errada, usuário inexistente,
  inativo ou sem perfil, formulário de outra sessão não entra, cookie `HttpOnly`/`SameSite` trocado no login, logout só
  pelo botão, novo login encerra a sessão anterior, limite de tentativas;
- `02-permissoes.spec.js`: menu e acesso conforme o perfil, incluir e alterar como permissões separadas, páginas
  antigas, templates e fragmentos fechados pela URL, cabeçalhos de segurança, página de erro sem detalhes e monitoramento;
- `03-cadastros-em-modais.spec.js`: modais de usuários, perfis e produtos (abrir, validar, incluir, salvar, conflito de
  versão, fechar por Esc, X e Cancelar/Fechar e reabrir com outro registro), o painel de perfis, a volta à primeira
  página ao pesquisar e a recusa do servidor sem concessão sobre o usuário ou perfil; as ações das linhas abrem pelo menu
  Ações; no produto, a aba Imagem recusa arquivo que não é imagem pelo conteúdo, mostra a prévia, só envia ao bucket ao
  salvar, abre a aba com erro de validação e o visualizar mostra a imagem e o nome do arquivo, sem a URL;
- `04-usuarios-logados.spec.js`: filtro, limpar e encerrar a sessão de outro usuário.

Qualquer violação de CSP, erro de JavaScript, erro no console ou resposta 5xx faz o teste falhar (`helpers/fixtures.js`).

Para rodar um spec só: `npx playwright test tests/03-cadastros-em-modais.spec.js`.
