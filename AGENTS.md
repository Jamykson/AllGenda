# Guia do repositório AllGenda

## Estrutura do projeto

- `frontend/`: aplicação Nuxt 4 e Vue 3, escrita em TypeScript.
- `framework/`, `allgenda/`, `rpgenda/` e `tatamebook/`: back-end Spring Boot com Java 25, Maven (multi-módulo, com `pom.xml` e `mvnw` na raiz), Spring MVC, Spring Data JPA e PostgreSQL.
- O cliente da API do front-end é configurado em `frontend/app/plugins/axios.ts`.
- O back-end é um framework com uma aplicação instanciada nele, em módulos Maven: `framework` (o núcleo, uma biblioteca), `allgenda`, `rpgenda` e `tatamebook` (as aplicações, que dependem dele); `docs/framework/` explica o projeto:
  - `framework/src/main/java/com/allgenda/framework/`: o núcleo (pontos fixos) e os pontos variáveis. Pacotes `model` (Grupo, Encontro, Evento, Anotacao...), `acesso` (AcessoAoGrupo: participante aceito e dono), `assistente` (AssistenteBase), `recomendacao` (Recomendador), `repository`, `service`, `exception`, `config` e os controllers neutros (login, cadastro, participantes, convites, recorrência, anotações, tags e imagens do encontro), com DTOs e mappers próprios em `controller/`, `dto/` e `mapper/`.
  - `allgenda/src/main/java/com/allgenda/aplicacao/allgenda/`: a aplicação AllGenda (Disciplina, Aula, Avaliacao, RecomendadorAllGenda, AssistenteTutor) e a camada web só do que depende dos tipos dela (disciplinas, aulas, avaliações, assistente e recomendações): endpoints em `controller/`, DTOs em `dto/` e mappers em `mapper/`.
  - `rpgenda/src/main/java/com/allgenda/aplicacao/rpgenda/`: a segunda aplicação, uma mesa de RPG (Campanha, Sessao, SessaoEspecial, RecomendadorMesaRpg, AssistenteCronista), com a mesma estrutura do AllGenda. É o modelo para uma aplicação nova (`docs/framework/README.md`, "Como criar uma aplicação").
  - `tatamebook/src/main/java/com/allgenda/aplicacao/tatamebook/`: a terceira aplicação, turmas de artes marciais (Turma, Treino, EventoTatame, RecomendadorTatameBook, AssistenteParceiroDeTreino), com a mesma estrutura do RPGenda.
  - O front é um só: `frontend/app/config/aplicacoes/<app>.ts` diz os termos, os campos e as rotas de cada aplicação, e `NUXT_PUBLIC_APLICACAO` escolhe qual. Uma tradução na borda (`plugins/axios.ts`, `utils/apiDaAplicacao.ts`) converte o dialeto do AllGenda para a API da aplicação. Textos e campos específicos de uma aplicação não ficam no código das telas: vão na configuração. Os termos podem ser masculinos (`generos` na configuração): nas telas, artigos e concordâncias junto de um termo vêm de `useAplicacao().g` (`utils/genero.ts`), nunca escritos fixos.
  - O núcleo nunca importa `com.allgenda.aplicacao`: o módulo `framework` não depende de nenhuma aplicação, então o Maven nem compila. Os services do núcleo recebem e devolvem entidades e records neutros; a conversão de e para DTOs fica nos controllers. O núcleo usa só vocabulário genérico (grupo, encontro, evento; o teste `NucleoUsaVocabularioGenericoTest` garante).

## Ferramentas

O `mise.toml` da raiz prepara o ambiente de desenvolvimento com o [mise](https://mise.jdx.dev): fixa as versões das ferramentas (Java 25, Node 24), define as variáveis de ambiente (`DB_*`, `JWT_SECRET`, o usuário de teste `DEV_USUARIO_*` e `API_COM_USUARIO_DE_TESTE`) e declara as tarefas. Rode `mise trust && mise install` uma vez, ou rode `./iniciar-allgenda.sh`, que também instala o mise e roda `mise run setup`. Ajustes locais, como `NUXT_PUBLIC_API_BASE`, vão num `mise.local.toml`, que é ignorado pelo Git.

## Comandos comuns

Rode-os de qualquer lugar do repositório (`mise tasks` lista todos):

- `mise run setup` sobe o banco, instala as dependências do front-end e compila o back-end.
- `mise run dev` sobe o banco, o back-end e o front-end juntos.
- `mise run backend:dev` / `mise run frontend:dev` iniciam só um dos lados.
- `mise run test` roda os testes do back-end. Eles usam um banco H2 em memória, então não precisam de PostgreSQL.
- `mise run build` gera o jar do back-end e o build do front-end.
- `mise run rpgenda:dev` sobe o banco, o back-end (porta 8081) e o front-end (porta 3001) do RPGenda; `rpgenda:backend` / `rpgenda:frontend` iniciam só um dos lados; `db:rpgenda` cria o banco `rpgenda` (as tarefas do RPGenda já chamam essa).
- `mise run tatamebook:dev` sobe o banco, o back-end (porta 8082) e o front-end (porta 3002) do TatameBook; `tatamebook:backend` / `tatamebook:frontend` iniciam só um dos lados; `db:tatamebook` cria o banco `tatamebook`.
- `mise run db:up`, `db:down`, `db:psql`, `db:logs` e `db:reset` gerenciam o banco local.

Os comandos de base continuam funcionando diretamente, desde que as ferramentas e as variáveis do mise estejam ativas: `npm run dev` / `npm run build` dentro de `frontend/`, e `./mvnw -pl allgenda -am spring-boot:run` / `./mvnw test` na raiz do repositório.

O PostgreSQL roda em Docker pelo `compose.yaml`, em `localhost:5433`, com um banco chamado `allgenda` (o RPGenda e o TatameBook usam bancos próprios, `rpgenda` e `tatamebook`, no mesmo PostgreSQL, criados por `mise run db:rpgenda` e `mise run db:tatamebook`). O `application.properties` lê a conexão das variáveis `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER` e `DB_PASSWORD` definidas no `mise.toml` e, sem elas, usa esses mesmos valores. Os testes do back-end rodam num banco H2 em memória, com uma chave JWT própria (`allgenda/src/test/resources/application.properties`), então não precisam de PostgreSQL. O back-end exige `JWT_SECRET` (ao menos 32 bytes); o `mise.toml` define um valor só para desenvolvimento, que pode ser trocado no `mise.local.toml` ou no ambiente. Ao iniciar, o back-end cria o usuário de teste a partir de `DEV_USUARIO_*`, se ele não existir (`framework/config/UsuarioTesteInitializer.java`). Só no `nuxt dev` e com `API_COM_USUARIO_DE_TESTE=true` (desligado por padrão), o front-end obtém um token com esse usuário para as chamadas à API quando não tem nenhum; nenhuma tela muda, então a tela de login continua aparecendo. O token fica a cargo de `composables/useAuth.ts` e dos interceptors em `plugins/axios.ts`. O assistente de IA da página da aula chama a API da Anthropic pelo back-end e precisa de `ANTHROPIC_API_KEY` (pessoal, no `mise.local.toml`); com `ASSISTENTE_FORNECEDOR=gemini`, usa a API do Gemini e precisa de `GEMINI_API_KEY`; sem ela, o endpoint responde 503 e o resto do app funciona. Os testes nunca chamam a API: usam um modelo falso.

## Rodar e testar no navegador

- A tela de login (`frontend/app/pages/index.vue`) chama a API e guarda a sessão com `useAuth`. Cadastro usa `POST /api/usuarios` e retorna ao login. Rotas internas exigem token; respostas 401 em rotas protegidas encerram a sessão e redirecionam para o login.
- Com `API_COM_USUARIO_DE_TESTE=true`, somente no `nuxt dev`, o primeiro acesso direto a uma rota interna pode obter token do usuário de teste. Um 401 encerra essa sessão também. Login e cadastro continuam públicos. O padrão é `false`; ajustes locais usam `mise.local.toml`.
- `/avaliacoes` cadastra e lista provas/entregas por disciplina; `/convites` envia convites e permite aceitar/recusar pendentes. Ambos usam a API real com token.
- Todos os clones da máquina usam o mesmo volume do banco (`allgenda_pgdata`), porque o projeto do Compose se chama `allgenda`. Um banco antigo mantém os dados e o usuário de teste anteriores, e o back-end não atualiza um usuário de teste que já existe. Se o login do usuário de teste falhar, `mise run db:reset` recria o banco, mas apaga os dados locais: confirme com o usuário antes.
- Na primeira execução depois de um clone, o Vite otimiza dependências e recarrega a página, o que pode limpar um formulário recém-preenchido. Basta tentar de novo.

## Orientações para mudanças

- Mantenha as mudanças no front-end coerentes com os padrões existentes de Nuxt/Vue (Composition API) e TypeScript.
- Mantenha as responsabilidades do back-end nas camadas existentes: controller, service, repository, DTO, mapper, model e exception. Regra que vale para qualquer aplicação vai para `framework`; o que é só do AllGenda (rotas, JSON, papéis DONO/MEMBRO, textos do tutor) vai para `aplicacao/allgenda`.
- Preserve os nomes em português e a linguagem voltada ao usuário onde fizer sentido.
- Prefira mudanças focadas e rode o build do front-end ou os testes do back-end correspondentes ao código alterado.
