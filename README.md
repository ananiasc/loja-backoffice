# loja-backoffice

Painel administrativo da loja, com login de verdade, perfis, permissões e controle de acesso por tela. Usa:

- Java 21
- Spring Boot 4.2.0, Spring Security 7.2
- JoinFaces 6.2.0
- PrimeFaces 16.0.4 (temas do `primefaces-themes`)
- PostgreSQL, com Flyway no schema próprio `backoffice`

## Banco

O painel usa o mesmo banco e as mesmas credenciais do `loja-backend`, mas tudo dele fica no schema `backoffice`,
inclusive o histórico do Flyway (`backoffice.flyway_schema_history`). Nada é criado nem alterado no schema `public`.
Na primeira subida, o Flyway cria o schema e aplica as migrações de `src/main/resources/db/migration`.

## Variáveis de ambiente

| variável | uso |
|---|---|
| `LOJA_DB_URL` | URL JDBC do banco (ex.: `jdbc:postgresql://localhost:5432/loja`) |
| `LOJA_DB_USUARIO` | usuário do banco |
| `LOJA_DB_SENHA` | senha do banco |
| `LOJA_BO_ADMIN_LOGIN` | login do primeiro administrador |
| `LOJA_BO_ADMIN_SENHA` | senha do primeiro administrador (mínimo de 8 caracteres, com letra e número) |
| `LOJA_BO_COOKIE_SEGURO` | `true` (padrão) marca o cookie da sessão como `Secure`; use `false` só localmente, sem HTTPS |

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
- Incluir e alterar são permissões separadas: a tela de cadastro sem `id` exige incluir; com `id`, alterar.
- Salvar e excluir conferem a permissão também no serviço, não só no botão.
- Quem não é administrador só concede permissões que tem e só altera usuários e perfis que não passam das suas.
- Sempre sobra ao menos um usuário administrador ativo.
- Trocar a senha, inativar o usuário ou mudar os perfis e as permissões dele encerra as sessões abertas.

## Telas

- `login.xhtml`, `acessoNegado.xhtml`, `erro.xhtml`
- `app/inicio.xhtml`, `app/produtos.xhtml`, `app/aparencia.xhtml`
- `app/usuario/listar.xhtml`, `cadastro.xhtml`, `visualizar.xhtml`
- `app/perfil/listar.xhtml`, `cadastro.xhtml`, `visualizar.xhtml`
- `app/administracao/sessoes.xhtml`: usuários logados, com a opção de encerrar a sessão
- `app/senha.xhtml`: troca da própria senha

O layout comum fica em `template/layout.xhtml`, que não abre pela URL. Para criar uma tela, adicione o arquivo em
`app/`, a permissão em uma migração e em `model/CodigoPermissao`, a entrada em `security/Pagina` e o item no menu.

## Pacotes

Pacotes são camadas, com nome em inglês; classes, métodos e campos em português, como no `loja-backend`:
`config`, `controller` (beans JSF), `dto`, `exception`, `model`, `repository`, `service`, `security` (e
`security/login`) e `util`. Nos testes, os auxiliares ficam em `support` e `TesteDeIntegracao` na raiz.

## Monitoramento

`/actuator/health` responde só o status para todos; os detalhes e os demais endpoints exigem a permissão
`MONITORAMENTO_VISUALIZAR`.

## Testar

```bash
./mvnw test
```

Os testes de integração sobem um PostgreSQL 16 em container (Testcontainers), então precisam do Docker.
