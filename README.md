# AllGenda

Sistema de agenda acadêmica com anotações contextualizadas (disciplina → aula → anotação),
tags, provas/entregas e colaboração entre colegas por disciplina.

- `framework/`: o núcleo do back-end, uma biblioteca Maven (Spring Boot, Java 25)
- `allgenda/`: a aplicação AllGenda, que usa o `framework` (Spring Boot, PostgreSQL)
- `rpgenda/` e `tatamebook/`: a segunda e a terceira aplicações (mesa de RPG e turmas de artes marciais)
- `pom.xml` e `mvnw`: o Maven pai e o wrapper, na raiz
- `frontend/`: front-end (Nuxt 4, Vue 3, TypeScript)
- `docs/api-contrato.md`: contrato da API (endpoints, erros e exemplos)
- `mise.toml` e `compose.yaml`: ferramentas, variáveis de ambiente, tarefas e banco de dados
- `docs/framework/`: o projeto do framework (veja o `README.md` dessa pasta)

## Estrutura do back-end

O back-end é um framework de **gestão colaborativa de encontros e conteúdo por grupos**, com o AllGenda
instanciado nele, o RPGenda (mesa de RPG) como segunda aplicação e o TatameBook (turmas de artes marciais) como terceira.
O Maven tem quatro módulos: o núcleo (`framework/`) e as aplicações (`allgenda/`, `rpgenda/` e `tatamebook/`), que dependem do primeiro:

- `com.allgenda.framework` (módulo `framework`): o núcleo. Grupo, Encontro, Evento, Anotação, participação, tags, recorrência,
  imagens, usuários e autenticação, o acesso (participante aceito e dono) e o fluxo do assistente de IA e das
  recomendações. Os três pontos variáveis são por herança: os tipos de grupo, encontro e evento (subclasses com
  ganchos `rotulo()`, `resumo()` e `validarAplicacao()`), o `Recomendador` e o `AssistenteBase`.
- `com.allgenda.aplicacao.allgenda` (módulo `allgenda`): a aplicação AllGenda. Disciplina, Aula e Avaliação são subclasses de
  Grupo, Encontro e Evento; `RecomendadorAllGenda` e `AssistenteTutor` herdam do núcleo. Os controllers, DTOs
  e mappers das rotas `/api/disciplinas`, `/api/aulas`, `/api/avaliacoes` etc. ficam aqui; os controllers genéricos (participantes, convites, recorrência, anotações, tags, imagens) estão no núcleo, com rotas neutras (`/api/grupos/...`, `/api/encontros/...`).

- `com.allgenda.aplicacao.rpgenda` (módulo `rpgenda`): o RPGenda. Campanha, Sessão e Sessão especial são subclasses de Grupo, Encontro e Evento; `RecomendadorMesaRpg` e `AssistenteCronista` herdam do núcleo; rotas `/api/campanhas`, `/api/sessoes`, `/api/sessoes-especiais`.

- `com.allgenda.aplicacao.tatamebook` (módulo `tatamebook`): o TatameBook. Turma, Treino e EventoTatame são subclasses de Grupo, Encontro e Evento; `RecomendadorTatameBook` e `AssistenteParceiroDeTreino` herdam do núcleo; rotas `/api/turmas`, `/api/treinos`, `/api/eventos`. Ele entrou sem nenhuma mudança no núcleo.

O núcleo não depende das aplicações: as subclasses é que o estendem. Como são módulos separados,
o Maven impede o núcleo de importar a aplicação. Uma nova aplicação é um novo módulo irmão de `allgenda/` (veja
`docs/framework/README.md`, "Como criar uma aplicação"). O front-end é um só: cada aplicação tem um arquivo de
configuração em `frontend/app/config/aplicacoes/` (termos e o gênero deles, campos, rotas, cores), escolhido por `NUXT_PUBLIC_APLICACAO`.

## Como rodar

O projeto usa o [mise](https://mise.jdx.dev) para instalar as ferramentas (Java 25 e Node 24),
definir as variáveis de ambiente e padronizar as tarefas. O banco (PostgreSQL 16) sobe em Docker.

### Início rápido (com Docker)

```bash
# Instala o mise (se faltar) e prepara o ambiente.
./iniciar-allgenda.sh
# Se o mise já estiver instalado, dá para trocar esse script por:
# mise trust && mise install && mise run setup

# Inicia banco, back-end e front-end
mise run dev
```

Entre com o usuário de teste ou crie uma conta na tela de cadastro. Login e cadastro já chamam a API real.

O back-end fica em `http://localhost:8080` e o front-end em `http://localhost:3000`.

### Primeiro acesso no navegador

- **Login e cadastro usam a API real.** Entre com `aluno@gmail.com` / `12345678` (usuário criado no desenvolvimento) ou crie sua conta. O token é guardado por uma hora e enviado nas chamadas seguintes. As páginas internas exigem sessão; uma resposta 401 limpa o token e leva ao login.
- **O modo de usuário de teste automático é opcional.** O padrão é desligado. Com `API_COM_USUARIO_DE_TESTE=true` no `mise.local.toml`, apenas no `nuxt dev`, o primeiro acesso direto a uma rota interna pode obter um token de teste. Ele não renova uma sessão que recebe 401.
- **Provas, entregas e convites** estão no menu lateral. Avaliações são cadastradas e listadas por disciplina, com as futuras da mais próxima para a mais distante. Donos podem convidar colegas já cadastrados; destinatários aceitam ou recusam em `/convites`.
- **O banco do Docker continua existindo depois de um novo clone.** Todo clone na máquina usa
  o mesmo volume (`allgenda_pgdata`), com os dados e o usuário de teste que já estavam lá, e o
  back-end não atualiza um usuário de teste que já existe. Se o login do usuário de teste
  falhar, rode `mise run db:reset` (apaga os dados locais) e inicie de novo para recriá-lo.
- **Na primeira execução, a página pode recarregar sozinha.** O Vite otimiza dependências na
  primeira vez que uma página as usa e recarrega o navegador, o que limpa o formulário. Basta
  preencher de novo.

### Sem Docker (PostgreSQL próprio)

1. Tenha o PostgreSQL na porta **5433**, com o banco `allgenda` e o usuário `allgenda_user`
   (senha `alljgc`, ou outra que você informe em `DB_PASSWORD`).
2. Rode o back-end com as variáveis do `mise.toml` ativas, a partir da raiz do repositório:
   ```bash
   mise exec -- ./mvnw -pl allgenda -am spring-boot:run
   ```
   Sem o mise, defina `JWT_SECRET` você mesmo antes de rodar (veja "Configuração").
   Em uma IDE, coloque `JWT_SECRET` nas variáveis de ambiente da configuração de execução.
3. Rode o front-end com `npm install` e `npm run dev` dentro de `frontend/`.

> As tarefas `mise run dev` e `mise run backend:dev` sobem o banco com Docker.
> Sem Docker, use o comando do passo 2.

### Rodar o RPGenda

O RPGenda usa o **mesmo PostgreSQL** (mesmo contêiner Docker) do AllGenda, mas um **banco só dele**, chamado `rpgenda`.
Um volume de banco que já existia não tem esse banco, então ele é criado por uma tarefa idempotente (`mise run db:rpgenda`,
que as tarefas abaixo já chamam; se o banco já existe, ela só avisa). Rode sempre da raiz do repositório:

```bash
mise run rpgenda:dev        # banco + back-end (http://localhost:8081) + front-end (http://localhost:3001)
```

ou, em dois terminais, `mise run rpgenda:backend` e `mise run rpgenda:frontend`. O AllGenda continua em
`http://localhost:8080` / `http://localhost:3000` e os dois podem rodar ao mesmo tempo. Cada banco tem os próprios
usuários: o usuário de teste (`DEV_USUARIO_*`) é criado nos dois.

### Rodar o TatameBook

O TatameBook segue o mesmo esquema, com o banco `tatamebook` (criado por `mise run db:tatamebook`) e as portas 8082 e 3002:

```bash
mise run tatamebook:dev     # banco + back-end (http://localhost:8082) + front-end (http://localhost:3002)
```

ou, em dois terminais, `mise run tatamebook:backend` e `mise run tatamebook:frontend`. As três aplicações podem rodar ao mesmo tempo.

## Tarefas (`mise tasks` lista todas)

| Comando | O que faz |
|---|---|
| `mise run setup` | Sobe o banco, instala o front-end e compila o back-end |
| `mise run dev` | Inicia banco, back-end e front-end |
| `mise run backend:dev` / `frontend:dev` | Inicia só um dos lados |
| `mise run test` | Roda os testes do back-end |
| `mise run build` | Gera o jar do back-end e o build do front-end |
| `mise run rpgenda:dev` | Inicia banco, back-end (8081) e front-end (3001) do RPGenda |
| `mise run rpgenda:backend` / `rpgenda:frontend` | Inicia só um dos lados do RPGenda |
| `mise run db:rpgenda` | Cria o banco `rpgenda` no PostgreSQL, se ainda não existir |
| `mise run tatamebook:dev` | Inicia banco, back-end (8082) e front-end (3002) do TatameBook |
| `mise run tatamebook:backend` / `tatamebook:frontend` | Inicia só um dos lados do TatameBook |
| `mise run db:tatamebook` | Cria o banco `tatamebook` no PostgreSQL, se ainda não existir |
| `mise run db:up` / `db:down` | Sobe / para o PostgreSQL |
| `mise run db:psql` / `db:logs` | Abre o `psql` / acompanha os logs |
| `mise run db:reset` | Para o PostgreSQL e **apaga os dados** (pede confirmação) |

## Configuração

As variáveis ficam em `[env]` no `mise.toml`:

| Variável | Padrão | Observação |
|---|---|---|
| `DB_HOST`, `DB_PORT`, `DB_NAME` | `localhost`, `5433`, `allgenda` | Conexão com o banco |
| `DB_USER`, `DB_PASSWORD` | `allgenda_user`, `alljgc` | Credenciais **somente de desenvolvimento** |
| `JWT_SECRET` | valor de desenvolvimento no `mise.toml` | Chave de assinatura dos tokens (mínimo de 32 bytes) |
| `DEV_USUARIO_NOME`, `DEV_USUARIO_EMAIL`, `DEV_USUARIO_SENHA` | `Aluno Teste`, `aluno@gmail.com`, `12345678` | Usuário de teste, **somente de desenvolvimento** (veja "Autenticação") |
| `API_COM_USUARIO_DE_TESTE` | `false` | `true` faz o front usar o usuário de teste nas chamadas à API (só no `nuxt dev`); não pula a tela de login |

O `JWT_SECRET` do `mise.toml` serve **apenas para desenvolvimento**. O back-end não tem valor
padrão para ele e não sobe sem uma chave definida, então um ambiente real precisa de uma chave
própria, aleatória e fora do Git.

Para ajustes só na sua máquina, crie o arquivo `mise.local.toml` (ele não vai para o Git):

```toml
[env]
JWT_SECRET = "cole-aqui-um-valor-aleatorio"
NUXT_PUBLIC_API_BASE = "http://localhost:8080"
```

Para gerar um valor aleatório: `openssl rand -base64 48`.

## Autenticação

Quase todos os endpoints exigem um token. Cadastre-se em `POST /api/usuarios`, entre em
`POST /api/auth/login` e envie `Authorization: Bearer <token>` nas demais requisições
(o token vale por 1 hora). Os detalhes estão em `docs/api-contrato.md`.

### Usuário de teste

Ao iniciar, o back-end cria um usuário de teste, se ele ainda não existir. Assim, todo banco
de desenvolvimento novo já tem com quem entrar, inclusive depois de `mise run db:reset`:

- e-mail: `aluno@gmail.com`
- senha: `12345678`

As credenciais vêm das variáveis `DEV_USUARIO_*` do `mise.toml`. Sem elas, o usuário não é
criado; os testes e qualquer outro ambiente não o recebem.

### Usar o usuário de teste nas chamadas à API

Além do login real, o front pode obter um token do usuário de teste na primeira chamada sem sessão, somente no desenvolvimento. Esse atalho fica **desligado por padrão**.

**Para ligar** só na sua máquina, rode `mise set --file mise.local.toml API_COM_USUARIO_DE_TESTE=true`, ou
coloque no `mise.local.toml`:

```toml
[env]
API_COM_USUARIO_DE_TESTE = "true"
```

Depois, reinicie o front (`mise run dev`).

**Para desligar**, rode `mise unset --file mise.local.toml API_COM_USUARIO_DE_TESTE` e reinicie
o front. Assim vale de novo o `false` do `mise.toml`. Não esqueça o `--file`: sem ele, o
`mise unset` apaga a variável do `mise.toml` compartilhado.

**Como usar:** abra `/disciplinas` ou `/agenda` diretamente para obter o primeiro token de teste, ou entre normalmente pela tela de login. Quando uma chamada protegida recebe 401, a sessão é encerrada e você precisa entrar novamente.

Isso só funciona com o front rodando em modo de desenvolvimento (`mise run dev`,
`mise run frontend:dev` ou `npm run dev`); não existe no build de produção. Quando ligado, a
senha de teste fica visível no navegador, por isso esse usuário nunca deve existir fora do
banco de desenvolvimento.

## Testes

`mise run test` (ou `./mvnw test` na raiz) usa um banco H2 em memória e uma chave
JWT própria de teste (`allgenda/src/test/resources/application.properties`). Não precisa de
PostgreSQL nem de Docker.

## Problemas comuns

- **`Could not resolve placeholder 'JWT_SECRET'`**: o back-end foi iniciado sem as variáveis do
  mise. Use `mise run backend:dev`, `mise exec -- ./mvnw -pl allgenda -am spring-boot:run`, ou defina `JWT_SECRET`
  no ambiente.
- **Porta 5433 ocupada**: há um PostgreSQL antigo rodando (por exemplo, instalado direto na
  máquina). Pare-o antes de `mise run db:up`, ou mude `DB_PORT` no `mise.local.toml`.
- **Dados antigos do banco**: o banco do Docker começa vazio; os dados de um PostgreSQL
  anterior não são migrados.
- **Banco criado antes do framework**: as tabelas mudaram (`grupos`, `encontros`, `eventos`,
  `disciplinas`, `aulas`...) e o `ddl-auto=update` não converte as antigas. Recrie o banco com
  `mise run db:reset` (apaga os dados locais, que eram só de teste).

## Notas:

- Testado no Windows com mise e Docker. As tarefas já têm run_windows para o Maven.
