# loja-backoffice

Exemplo com login mockado, layout com cabeçalho, menu lateral e rodapé, e cadastro de produtos em memória. Usa:

- Java 21
- Spring Boot 4.2.0
- JoinFaces 6.2.0
- PrimeFaces 16.0.4

## Executar

```bash
./mvnw spring-boot:run
```

Acesse http://localhost:8080 e entre com qualquer usuário e senha.

## Telas

- `login.xhtml`: login mockado, que aceita qualquer usuário e senha preenchidos
- `app/inicio.xhtml`: resumo do estoque
- `app/produtos.xhtml`: cadastro de produtos
- `app/aparencia.xhtml`: troca do tema do PrimeFaces

O layout comum fica em `template/layout.xhtml`. Para criar uma tela, adicione um arquivo em `app/` que use esse template e inclua um `p:menuitem` no menu.

## Tema

O tema padrão é o `aura-light-emerald`, o primeiro da lista em `TemaBean`. Os demais vêm do `primefaces-themes`, já incluído pelo starter do JoinFaces.

## Testar

```bash
./mvnw verify
```
