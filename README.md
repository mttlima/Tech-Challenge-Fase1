# MT Food Manager - FIAP Tech Challenge - Fase 1

Sistema de gestão de restaurantes desenvolvido para a pós-graduação da FIAP.
A Fase 1 concentra-se no backend Spring Boot de gestão de usuários (cliente e
dono de restaurante) e validação de login. O frontend Angular é uma parte
adicional solicitada para este projeto.

## Estado atual

O backend Spring Boot foi gerado na raiz com Maven Wrapper, classe principal,
configuração inicial e teste de carregamento de contexto. As dependências incluem
Spring MVC, Spring Data JPA, PostgreSQL Driver, Validation, Actuator e Spring
Security. A configuração de segurança inclui autenticação HTTP Basic com
usuários persistidos, BCrypt e sessões stateless. O fluxo HTTP foi testado com
MockMvc e serviços simulados; a integração desta etapa com o banco ainda será validada.

O Dockerfile multi-stage e o Compose com backend e PostgreSQL 17 estão
configurados. O datasource usa variáveis de ambiente, sem criação automática
de tabelas pelo Hibernate ou inicialização paralela por scripts SQL. A migration
V1 foi aplicada pelo Flyway, criando a tabela `users`. A inicialização do ambiente,
o endpoint de saúde e as constraints da tabela foram verificados.

O arquivo Compose chama-se `docker-compose.yml`, conforme a padronização adotada
para a entrega. O `.env.example` contém as variáveis necessárias com valores
ilustrativos; a configuração local fica no `.env`, ignorado pelo Git.

O modelo de usuários, o repository, os DTOs, o mapper, os serviços de cadastro,
busca e autenticação e o tratamento HTTP de erros com ProblemDetail estão
implementados e compilados. O controller de cadastro e consultas está implementado,
com 19 testes aprovados de controller, serviços e autenticação, sem acesso ao banco.
Atualização, exclusão, troca de senha, endpoint de login, documentação
Swagger/OpenAPI, coleção Postman e pipelines ainda estão em desenvolvimento. O frontend contém
apenas a estrutura de pastas. Os arquivos `.gitkeep` permitem versionar os
diretórios vazios e podem ser removidos quando houver conteúdo. As cópias de
geração em `tmp/` e `temp/` são ignoradas pelo Git.

## Tecnologias e compilação

- Java 25 LTS.
- Spring Boot 4.2.1.
- Maven 3.10.2, definido pelo Maven Wrapper.
- PostgreSQL 17 em container; datasource configurado por variáveis de ambiente.

Coordenadas Maven: `br.com.fiap:mt-food-manager`. Pacote-base Java:
`br.com.fiap.restaurant`.

Na IDE, configure o Project SDK e o Maven Runner para usar JDK 25. No terminal
PowerShell, confirme que `JAVA_HOME` aponta para um JDK 25 e execute na raiz:

```powershell
.\mvnw.cmd -version
.\mvnw.cmd compile
```

O primeiro comando deve indicar Java 25. A compilação não inicia a aplicação nem
acessa o banco. O teste gerado com `@SpringBootTest` depende da configuração do
datasource para carregar o contexto. Ele foi executado com Java 25 e PostgreSQL
local: um teste aprovado, sem falhas ou erros. Para repeti-lo pela IDE ou pelo
Maven, configure as variáveis `SPRING_DATASOURCE_*` apontando para o banco local.

Para executar somente os testes unitários e HTTP com mocks, sem acessar o banco:

```powershell
.\mvnw.cmd --batch-mode --no-transfer-progress "-Dtest=UserControllerTest,UserServiceTest,UserAuthenticationServiceTest" clean test
```

Esses testes validam regras de cadastro, consultas, autenticação HTTP Basic,
validação de entrada e respostas ProblemDetail. Os repositories e serviços de
autenticação usados nos testes HTTP são simulados; esses testes não verificam
a persistência real.

## Endpoints de usuários

| Método | Caminho | Operação | Acesso |
| --- | --- | --- | --- |
| POST | `/api/v1/users` | Cadastro de cliente | Público |
| GET | `/api/v1/users?name=ana&page=0&size=20` | Busca paginada por nome | HTTP Basic |
| GET | `/api/v1/users/{id}` | Consulta por identificador | HTTP Basic |

O cadastro recebe `name`, `email`, `login`, `senha` e `endereco` e cria sempre
um usuário `CUSTOMER`. Campos desconhecidos são rejeitados. As respostas não
incluem senha ou hash. A paginação aceita páginas a partir de zero e tamanho
entre 1 e 100. O cadastro retorna `201` com o cabeçalho `Location`; dados
inválidos retornam `400`, consultas sem autenticação ou com senha incorreta
retornam `401`, usuário inexistente retorna `404` e duplicidades retornam `409`.

## Execução com Docker Compose

Requer Docker Desktop com containers Linux, Docker Compose e acesso à internet
para baixar imagens e dependências. Java e Maven locais não são necessários
para construir a imagem.

Execute os comandos na raiz do repositório. Configure um `.env` local com as
variáveis abaixo. O `.env` está ignorado pelo Git; suas credenciais não devem ser
versionadas. O `.env.example` contém as mesmas chaves e somente valores de
exemplo. Em um novo ambiente, crie a cópia se ainda não existir um `.env`:

```powershell
if (-not (Test-Path -LiteralPath .env)) {
    Copy-Item -LiteralPath .env.example -Destination .env
}
```

Defina sua senha local no `.env` antes de iniciar o banco.

| Variável | Finalidade | Exemplo |
| --- | --- | --- |
| `POSTGRES_DB` | Nome do banco | `mt_food_manager` |
| `POSTGRES_USER` | Usuário inicial do banco | `mt_food_manager` |
| `POSTGRES_PASSWORD` | Senha definida localmente | Não incluir credenciais reais na documentação |
| `POSTGRES_PORT` | Porta do banco no computador | `5432` |
| `BACKEND_PORT` | Porta do backend no computador | `8080` |

O usuário inicial definido pela imagem oficial do PostgreSQL tem privilégios de
superusuário. Esta configuração destina-se ao desenvolvimento local.

Valide a configuração sem imprimir as credenciais e construa a imagem:

```powershell
docker compose config --quiet
docker compose build backend
```

Esses comandos não iniciam os serviços. O Compose encontra automaticamente o
arquivo da raiz, tanto com a extensão `.yaml` quanto `.yml`.

Inicie o ambiente:

```powershell
docker compose up -d --build
docker compose ps
```

O backend aguarda o healthcheck do PostgreSQL antes de iniciar. Para acompanhar
a inicialização:

```powershell
docker compose logs -f backend db
```

Use `Ctrl+C` para sair dos logs sem parar os containers. Quando o backend estiver
iniciado, consulte a saúde da aplicação, considerando a porta do `.env`:

```powershell
Invoke-RestMethod -Uri http://localhost:8080/actuator/health
```

A resposta esperada é `status: UP`. O healthcheck configurado no Compose verifica
o PostgreSQL; o estado de execução do container do backend, por si só, não
confirma que a aplicação está pronta. Spring Security permanece habilitado. A
configuração permite a consulta de saúde sem mostrar detalhes e o cadastro em
`POST /api/v1/users` sem autenticação. As demais rotas exigem HTTP Basic.
O cadastro público cria apenas clientes; o endpoint dedicado de login ainda
será implementado.

O backend é publicado em `127.0.0.1:8080` e o PostgreSQL em `127.0.0.1:5432`,
considerando as portas padrão. Dentro da rede do Compose, o backend conecta-se
ao banco em `db:5432`; a porta publicada no computador não altera esse endereço.

Os dados são preservados no volume `mt-food-manager_postgres_data`, montado em
`/var/lib/postgresql/data`. Alterar as variáveis de criação do PostgreSQL no
`.env` após a primeira inicialização não altera automaticamente o banco ou a
senha já existentes.

Para parar o ambiente e remover os containers, preservando o volume:

```powershell
docker compose down
```

A remoção de volumes apaga os dados persistidos. O comando acima preserva o volume.

O Dockerfile usa JDK 25 com Maven Wrapper para gerar o JAR e JRE 25 para
executá-lo como usuário sem privilégios de administrador. O build compila os
fontes principais e de teste, mas não executa os testes, devido ao `-DskipTests`.
O `.dockerignore` limita o contexto a `pom.xml`, `mvnw`, `.mvn/` e `src/`.

Para executar pela IDE, configure na Run Configuration as variáveis
`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` e
`SPRING_DATASOURCE_PASSWORD`. Nesse caso, a URL será
`jdbc:postgresql://localhost:5432/mt_food_manager`, adaptada ao banco e à porta
locais. O Spring Boot não carrega automaticamente o `.env` do Compose.

## Organização do repositório

O backend utiliza a estrutura Maven, com código Java em `src/` na raiz,
com `postman/` e `docs/` ao lado. O `pom.xml`, o Maven Wrapper, o `Dockerfile` e
o Compose e o `.env.example` estão na raiz. `frontend/`,
`database/` e `devops/` complementam essa organização.

```text
.
├── .mvn/wrapper/maven-wrapper.properties
├── pom.xml
├── mvnw
├── mvnw.cmd
├── Dockerfile
├── .dockerignore
├── .gitignore
├── docker-compose.yml
├── .env.example
├── src/
│   ├── main/
│   │   ├── java/br/com/fiap/restaurant/
│   │   │   ├── MtFoodManagerApplication.java
│   │   │   ├── config/
│   │   │   ├── security/
│   │   │   ├── shared/
│   │   │   │   ├── exceptions/
│   │   │   │   ├── handlers/
│   │   │   │   └── validation/
│   │   │   ├── users/
│   │   │   │   ├── controllers/
│   │   │   │   ├── dtos/
│   │   │   │   │   ├── request/
│   │   │   │   │   └── response/
│   │   │   │   ├── entities/
│   │   │   │   ├── enums/
│   │   │   │   ├── mappers/
│   │   │   │   ├── repository/
│   │   │   │   └── services/
│   │   │   └── auth/
│   │   │       ├── controllers/
│   │   │       ├── dtos/
│   │   │       │   ├── request/
│   │   │       │   └── response/
│   │   │       └── services/
│   │   └── resources/
│   │       ├── application.properties
│   │       └── db/migration/
│   └── test/
│       ├── java/br/com/fiap/restaurant/
│       │   ├── MtFoodManagerApplicationTests.java
│       │   ├── users/
│       │   │   ├── controllers/
│       │   │   ├── repository/
│       │   │   └── services/
│       │   ├── auth/
│       │   │   ├── controllers/
│       │   │   └── services/
│       │   └── shared/handlers/
│       └── resources/
├── frontend/
│   ├── public/
│   │   ├── images/
│   │   └── icons/
│   └── src/
│       ├── app/
│       │   ├── core/
│       │   │   ├── guards/
│       │   │   ├── interceptors/
│       │   │   ├── models/
│       │   │   └── services/
│       │   ├── shared/
│       │   │   ├── components/
│       │   │   ├── directives/
│       │   │   ├── pipes/
│       │   │   └── validators/
│       │   ├── layout/
│       │   │   ├── header/
│       │   │   ├── footer/
│       │   │   └── shell/
│       │   └── features/
│       │       ├── auth/
│       │       │   ├── models/
│       │       │   ├── services/
│       │       │   └── pages/login/
│       │       └── users/
│       │           ├── models/
│       │           ├── services/
│       │           ├── components/user-form/
│       │           └── pages/
│       │               ├── user-list/
│       │               ├── user-create/
│       │               ├── user-edit/
│       │               └── user-password/
│       ├── environments/
│       └── styles/
├── database/
│   ├── scripts/
│   └── seeds/
├── devops/
│   ├── ci/
│   ├── docker/frontend/
│   └── scripts/
├── docs/
│   ├── architecture/
│   ├── api/
│   ├── database/
│   ├── evidence/
│   └── report/
└── postman/
```

## Backend: módulos de negócio com camadas internas

Pacote-base: `br.com.fiap.restaurant`. A classe principal `MtFoodManagerApplication`
está nesse pacote, acima de `users`, `auth` e dos pacotes de apoio.
É um único backend organizado como monólito modular; os diretórios não são
módulos Maven nem implicam a adoção de Spring Modulith.

| Pasta | Responsabilidade |
| --- | --- |
| `users/controllers` | Endpoints HTTP de cadastro, busca por nome, atualização, exclusão e troca de senha. |
| `users/dtos/request` | Contratos distintos para cadastro, atualização de dados e troca de senha. |
| `users/dtos/response` | Respostas públicas, sem senha ou hash. |
| `users/entities` | Entidades de persistência e objetos de valor de usuários. |
| `users/enums` | Tipos do domínio, como cliente e dono de restaurante, caso seja adotado enum. |
| `users/repository` | Acesso aos dados dos usuários. |
| `users/services` | Regras de negócio, unicidade de e-mail e atualização da data de alteração. |
| `users/mappers` | Conversão entre entidades e DTOs. |
| `auth/controllers`, `auth/dtos`, `auth/services` | Entrada, contratos e coordenação da validação de login. |
| `security` | Infraestrutura de hash, verificação de senha e futura configuração do Spring Security. |
| `config` | Configurações transversais, como OpenAPI e CORS. |
| `shared/exceptions`, `shared/handlers` | Exceções comuns e tratamento HTTP com ProblemDetail. |
| `shared/validation` | Validadores reutilizados entre módulos. |

Fluxo previsto: `Controller -> Service -> Repository`. Os serviços usam os
mappers para produzir DTOs; controllers não acessam repositories diretamente.
Entidades não são retornadas pela API. `auth` acessará operações expostas pelo
serviço de usuários, sem acessar diretamente seu repository. As assinaturas
entre módulos devem usar contratos e não expor entidades ou hashes de senha.

O módulo `auth` não precisa de entidade ou repository próprios para a validação
de login desta fase. Cliente e dono de restaurante pertencem ao mesmo módulo
`users`; não são dois cadastros independentes. A representação final dos tipos
de usuário e do endereço será definida e justificada na implementação.

Os testes Java acompanharão os pacotes das classes testadas. Recursos de teste
ficam em `src/test/resources`. A API deverá ser versionada (por exemplo,
`/api/v1/users`), com atualização de dados e troca de senha em endpoints distintos.
JWT continua sendo uma decisão opcional, conforme o enunciado.

## Frontend: infraestrutura, reutilização e funcionalidades

- `core`: infraestrutura global da aplicação. Serviços de sessão, guards,
  interceptors e modelos de erro HTTP poderão ficar aqui. Esta reserva de pastas
  não define um mecanismo de autenticação.
- `shared`: componentes visuais, pipes, diretivas e validadores genéricos,
  reutilizados por diferentes funcionalidades, sem regras de usuários ou login.
- `layout`: estrutura visual da aplicação, como cabeçalho, rodapé e shell.
- `features/auth`: contratos, serviço HTTP de login e página de login.
- `features/users`: contratos, serviço HTTP, formulário e páginas de usuários.
  A troca de senha tem página própria, acompanhando a separação exigida na API.
- `environments`: configurações de ambiente e endereço da API, sem segredos.
- `styles`: estilos globais e tokens visuais.
- `public`: arquivos estáticos servidos diretamente, como imagens e ícones.

O serviço HTTP de login pertence a `features/auth/services`; eventual estado
global da sessão pertence a `core/services`. Isso evita duplicar a mesma
responsabilidade nos dois locais. Modelos de negócio ficam na feature dona.

Na geração do Angular, o bootstrap ficará em `frontend/src/main.ts`; configurações
e rotas ficarão em `frontend/src/app`. A proposta é usar componentes standalone e rotas
carregadas sob demanda. Testes `*.spec.ts` ficarão próximos às classes testadas.
`shared` não deve depender de `features`, e `core` não deve importar features.

## Banco de dados, Docker e entrega

- `src/main/resources/db/migration`: local único das futuras migrations
  de schema versionadas; organização compatível com Flyway, ainda não configurado.
- `database/scripts`: scripts administrativos auxiliares, sem duplicar migrations.
- `database/seeds`: cargas locais ou de avaliação, apenas com dados fictícios.
  A estratégia de execução dessas cargas ainda será implementada.
- `docs/database`: modelo de dados, diagrama e dicionário de dados.
- `devops/ci`: arquivos auxiliares de integração contínua. O arquivo de entrada
  da pipeline ficará no local exigido pelo provedor escolhido.
- `devops/docker/frontend`: futuras configurações do servidor web do frontend.
- `devops/scripts`: scripts de apoio à execução e verificação do ambiente.
- `postman`: futura coleção JSON e environment com `baseUrl`.
- `docs/architecture`, `docs/api`, `docs/evidence` e `docs/report`: decisões de
  arquitetura, documentação da API, evidências e relatório técnico da entrega.

O `Dockerfile` da raiz contém o build multi-stage do backend. O Compose usa a
imagem oficial do PostgreSQL 17, volume nomeado e dependência do healthcheck do
banco. O `.env.example` documenta as variáveis para reprodução do ambiente.
O frontend ainda não tem imagem ou serviço no Compose.

O banco será PostgreSQL, conforme a escolha do projeto. A nomenclatura
proposta usa `snake_case` descritivo, como `users`, `password_hash` e `updated_at`,
com constraints explícitas como `uk_users_email`. O schema inicial está definido
na migration `V1__create_users.sql`.

O fluxo de Git utiliza `desenvolvimento` como branch de integração e branches
`feature/*` para as funcionalidades, com revisão por pull request e mensagens
Conventional Commits.

## Próximas etapas

A versão do Angular e o provedor de CI serão definidos nas próximas etapas.
As versões do backend estão registradas no `pom.xml`, no Maven Wrapper e no
Dockerfile; a versão principal do PostgreSQL está definida no Compose.
