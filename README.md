# loja-backoffice

Painel administrativo da loja, com login de verdade, perfis, permissões e controle de acesso por tela.

## Projetos da loja

A loja é formada por três repositórios que usam o mesmo banco PostgreSQL e o mesmo bucket de imagens (RustFS):

| projeto | o que é | porta local |
|---|---|---|
| [loja-backoffice](https://github.com/ananiasc/loja-backoffice) (este repositório) | painel administrativo (JSF/PrimeFaces): cadastra produtos, categorias, seções, estilos e bloqueia clientes; dono de todas as migrações do banco | 8080 |
| [loja-backend](https://github.com/ananiasc/loja-backend) | API REST usada pelo site: lê o catálogo, cadastra e autentica clientes e serve as imagens | 8081 |
| [loja-frontend](https://github.com/ananiasc/loja-frontend) | site da loja para os clientes (Angular com SSR) | 4200 |

Como se relacionam:

- O **backoffice** cria e altera a estrutura do banco (Flyway) e grava os dados do catálogo e as imagens no bucket.
- O **backend** não tem migrações: valida a estrutura criada pelo backoffice, lê o catálogo, grava só os clientes do
  site e entrega tudo ao site pela API.
- O **frontend** não acessa banco nem bucket: tudo passa pela API do backend, inclusive as imagens.

Para subir tudo localmente: banco e RustFS no ar, depois o backoffice (aplica as migrações), o backend e o site.

## Tecnologias

O painel usa:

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
  O backoffice grava `public.produto`, `public.categoria`, `public.secao` (com os itens em `public.secao_produto`) e
  `public.estilo`; de `public.cliente` só lê, e grava apenas as colunas de bloqueio (`ativo`, `motivo_bloqueio`,
  `data_bloqueio`, `usuario_bloqueio`), nunca nome, e-mail nem senha. As do painel (usuário, perfil e permissão) ficam
  em `backoffice`, o schema padrão.
- As migrações ficam em `src/main/resources/db/migration`, no formato `V0.x.y__descricao_snake_case.sql`, e constroem
  e evoluem a estrutura do banco (tabelas, colunas, índices e as permissões do painel) dos schemas `public` e
  `backoffice`.
- Toda mudança nas tabelas do projeto fica no histórico do Hibernate Envers, com uma coluna `<propriedade>_mod` que
  diz o que mudou em cada revisão. As tabelas de `public` têm a sua `<tabela>_aud` no schema `auditoria`, e as de
  `backoffice`, no schema `auditoria_backoffice`, separadas para que o acesso a um lado não dê acesso ao outro. As
  revisões (número, data e hora e o login do usuário do painel, nulo sem sessão) ficam em `auditoria_backoffice.revinfo`.
  `versao` e as colunas de senha não entram no histórico.
- **Toda escrita passa pela entidade**, pelo JPA (e por isso pelo Envers): nada de `update`/`delete` em SQL nativo,
  JPQL com `@Modifying`, `executeUpdate` ou `JdbcTemplate`. Consulta nativa só de leitura pode. Até a troca de tema da
  Aparência carrega o usuário e muda o campo na entidade, somando a versão e gerando revisão.
- **Regra permanente:** toda tabela nova em `public` nasce com a sua `_aud` em `auditoria`, e toda tabela nova em
  `backoffice` com a sua em `auditoria_backoffice`, na mesma migração. Quem grava a entidade (backoffice ou backend) a
  anota com `@Audited(withModifiedFlag = true)` e `@AuditTable` com o schema explícito. Ex.: quando vier `pedido`,
  gravado pelo backend, a migração daqui cria `public.pedido` e `auditoria.pedido_aud`.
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
| `LOJA_IMAGENS_ENDPOINT` | endereço do RustFS (S3) onde ficam as imagens dos produtos e dos estilos, o mesmo do backend |
| `LOJA_IMAGENS_BUCKET` | bucket das imagens |
| `LOJA_IMAGENS_CHAVE_ACESSO` / `LOJA_IMAGENS_CHAVE_SECRETA` | credenciais do RustFS |

As imagens de produto e de estilo (AVIF, WebP, PNG ou JPEG, até 5 MB, tipo conferido pelo conteúdo) vão ao bucket só
ao salvar, com nome novo `<slug>-<8 caracteres>.<ext>`; a coluna `imagem_url` (`public.produto` e `public.estilo`)
guarda `<endpoint>/<bucket>/<nome>`, o formato que o backend lê. O bucket acompanha a transação (evento
`ImagemTrocada`, tratado em `ImagemListener`): depois do commit, a imagem antiga é apagada se nenhum produto nem estilo
a usa mais; no rollback, a nova é apagada. Excluir o produto ou o estilo apaga a imagem dele do mesmo jeito. Falha ao
apagar do bucket não desfaz nada: só gera aviso no log.

Nenhum segredo fica no `application.yml` nem no git. Arquivos `.env` estão no `.gitignore`.

### Primeiro administrador

Na subida, se a tabela `usuario` estiver vazia, o painel cria o usuário `LOJA_BO_ADMIN_LOGIN` com a senha
`LOJA_BO_ADMIN_SENHA` (BCrypt custo 12), ligado ao perfil `Administrador`. Se já houver usuário, as duas variáveis são
ignoradas. Se a senha não atender à regra, a aplicação não sobe e diz o motivo. Depois do primeiro acesso, troque a
senha em **Alterar senha**.

## Executar

**Pré-requisitos:** Java 21 (o Maven vem pelo `./mvnw`), o PostgreSQL do `loja-backend` no ar e, para as imagens, o
RustFS.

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

- Cada usuário tem um ou mais perfis. Cada perfil tem permissões, agrupadas por área (Painel, Produtos, Categorias,
  Seções da página inicial, Estilos, Clientes, Usuários, Perfis, Administração). Perfil com **Administrador** marcado passa em todas.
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
- `app/produtos.xhtml`, `app/categorias.xhtml`, `app/secoes.xhtml`, `app/estilos.xhtml`, `app/usuarios.xhtml`,
  `app/perfis.xhtml`: listagem com os modais de visualizar, incluir e alterar
- `app/clientes.xhtml`: consulta de clientes (filtros por nome, e-mail e situação), com os modais
  `fragmentos/cliente/visualizarClienteModal.xhtml` e `fragmentos/cliente/bloqueioClienteModal.xhtml`
- `app/administracao/usuariosLogados.xhtml`: usuários logados, com a opção de encerrar a sessão

O que cada cadastro tem de particular:

- Produto: só aceita categoria ativa; não é excluído enquanto estiver numa seção.
- Categoria: slug gerado do nome e fixo depois de criado; `ativo`; não é excluída se tiver produto.
- Seção: slug gerado do título e fixo depois de criado; a do tipo Produtos tem os produtos escolhidos e ordenados
  num `p:pickList` (só produto ativo de categoria ativa); no máximo uma seção ESTILOS e uma AVALIACOES.
- Estilo: slug gerado do nome e fixo depois de criado; `ativo`; imagem como a do produto.
- Cliente: só consulta, sem incluir, alterar nem excluir, e a senha nunca é lida; bloquear e desbloquear com motivo
  (até 500 caracteres), gravando data e operador, exigem `CLIENTE_BLOQUEAR`.

Em `app/aparencia.xhtml`, o tema escolhido é gravado por usuário no banco (`backoffice.usuario.tema`) e carregado no
login.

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
2. Service em duas partes: a interface `service/<Coisa>Service`, com `listar`, `detalhar(id)`, `paraIncluir()`,
   `paraAlterar(id)`, `incluir`, `alterar` e `excluir(id)`, e a implementação `service/impl/<Coisa>ServiceImpl`, com
   `@Service` e `@Transactional`; quem usa depende da interface. Cada método começa com `acesso.exigir(...)` da sua permissão e recarrega o registro pelo id; `alterar` usa o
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
`config` (configurações do Spring e o `PrimeiroAdministradorConfig`, que na subida chama
`UsuarioService.criarPrimeiroAdministrador`), `controller` (beans JSF), `dto` (dados que entram e saem dos services,
inclusive as reservas de tentativa), `enums` (tipos fixos, como o de seção e o de arquivo de imagem), `event` (eventos
de domínio, como `ImagemTrocada`), `exception`, `lazy` (os `LazyDataModel` das tabelas paginadas), `listener` (quem
trata os eventos depois do commit ou do rollback, e o listener de revisão do Envers), `model`, `repository`,
`service` (só as interfaces `*Service`), `service/impl` (as implementações `<Nome>ServiceImpl`, e em
`service/impl/tentativa` a mecânica das janelas de tentativas usada pelo `LimiteDeTentativasServiceImpl`), `security`
(e `security/login`, só o que é do Spring Security), `specifications` (filtros e ordenação das listagens) e `util`
(funções puras, como `SlugUtil`, `ImagemUtil` e `TemaUtil`). Nos testes Java, as entidades em memória dos testes de service ficam em `support`. Os testes de tela não são Java: ficam na pasta `e2e/` na raiz do projeto.

## Monitoramento

`/actuator/health` responde só o status para todos; os detalhes e os demais endpoints exigem a permissão
`MONITORAMENTO_VISUALIZAR`.

## Testar

```bash
./mvnw test
```

Roda os testes de service e de regra (senha, formato de login, limite de tentativas, conferência de senha, specifications, o
`ImagemListener`)
com Mockito: repositories, `SessionRegistry` e demais dependências mockados, sem Spring e sem banco. `Acesso`,
`Concessao` e o `Validator` são os reais, porque são a regra de permissão e de validação que o teste confere.

Não há teste de banco, de migração nem de repository, e XHTML não tem teste próprio nem por HTTP simulando a página:
tela se testa só com Playwright, na pasta `e2e/` da raiz do projeto.

### Testes de tela (E2E)

Ficam em `e2e/`, na raiz do projeto, ao lado de `src/` e do `pom.xml`: um projeto Node com `@playwright/test`, fora do
Maven (`./mvnw verify` não roda E2E). A cada rodada o `global-setup` encerra o processo java que estiver na porta de
`E2E_BASE_URL`, sobe a aplicação com `./mvnw spring-boot:run` nessa porta, apontando para o banco do `.env`, e roda
`sql/limpar-cenario-e2e.sql`, que apaga os usuários (`e2e.`), os perfis, produtos, categorias, seções (com os itens) e
estilos (`e2e `) e os clientes (`e2e.*@teste.invalid`) de teste, com as linhas de auditoria deles e as revisões
que ficam vazias, e depois as imagens `e2e-` do bucket; o
`global-teardown` limpa de novo (banco e bucket), falha se sobrar imagem `e2e-` e derruba a aplicação.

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

   O `.env.example` aponta para o banco local (`loja`, 5432). O e2e grava e apaga só registros com prefixo `e2e`; a
   limpeza para com erro, sem apagar nada, se achar produto `e2e` em seção fora do prefixo ou registro fora do prefixo
   incluído (ou cliente bloqueado) por usuário de teste.

2. Instale e rode:

   ```bash
   cd e2e
   npm install
   npm run install:browsers
   npm test
   ```

3. Relatório HTML da última rodada: `npm run relatorio` (fica em `e2e/relatorio/html`). Falhas guardam screenshot e
   trace em `e2e/test-results/`; o log da aplicação fica em `e2e/evidencias/aplicacao.log`.

Os specs ficam em `e2e/tests/`, numerados, um por área do painel, e cobrem o fluxo de cada tela pelo navegador
(login, permissões, cadastros, imagens).

Qualquer violação de CSP, erro de JavaScript, erro no console ou resposta 5xx faz o teste falhar (`helpers/fixtures.js`).

Para rodar um spec só: `npx playwright test tests/03-cadastros-em-modais.spec.js`.
