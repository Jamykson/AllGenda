# O framework do AllGenda

O back-end é um framework de **gestão colaborativa de encontros e conteúdo por grupos**, e o AllGenda, o RPGenda e o TatameBook são as aplicações feitas em cima dele. O Maven tem quatro módulos: `framework/` (o núcleo, uma biblioteca), `allgenda/`, `rpgenda/` e `tatamebook/` (as aplicações, que dependem do núcleo). Cada um tem o seu pacote:

- `com.allgenda.framework`: o núcleo, com a parte que **não muda** de uma aplicação para outra.
- `com.allgenda.aplicacao.allgenda`, `com.allgenda.aplicacao.rpgenda` e `com.allgenda.aplicacao.tatamebook`: as aplicações, com a parte que **muda**.

O núcleo nunca importa a aplicação (o módulo `framework` não depende de nenhum outro, então nem compilaria) e **só usa vocabulário genérico**: grupo, encontro, evento, anotação (o teste `NucleoUsaVocabularioGenericoTest` confere que não aparecem nomes como disciplina ou aula nem rotas como `/api/disciplinas`). Os pontos variáveis do framework são todos feitos **por herança**: o núcleo define uma classe com um fluxo pronto e *ganchos*, e a aplicação cria uma subclasse que sobrescreve os ganchos.

## O que é fixo (núcleo)

- Modelo: `Grupo`, `Encontro`, `Evento`, `Anotacao`, `Participacao`, `Tag`, imagens, `Recorrencia`, `Usuario`.
- Acesso, com só duas regras (`AcessoAoGrupo`): **participante aceito** (ver, anotar, usar o assistente, ver as recomendações) e **dono** (criar, editar e excluir encontros e eventos, convidar, remover participantes, definir a recorrência, editar e excluir o grupo). O papel é o enum `PapelParticipacao` (`DONO` ou `MEMBRO`).
- Serviços, repositórios, autenticação, tags, imagens, visibilidade das anotações (a privada nunca sai do autor).
- O fluxo do assistente de IA e o fluxo das recomendações.

## Os três pontos variáveis

### 1. Tipos de grupo, encontro e evento

`Grupo`, `Encontro` e `Evento` são classes do núcleo; a aplicação cria subclasses (JPA, herança `JOINED`) com os campos próprios. Três ganchos, com comportamento padrão:

| Gancho | Em | Padrão | Para que serve |
|---|---|---|---|
| `rotulo()` | `Grupo` | o nome | como o grupo aparece ("código · nome" na disciplina) |
| `resumo()` | `Encontro` | `""` | uma linha sobre o encontro (o tópico, na aula) |
| `validarAplicacao()` | `Grupo`, `Encontro`, `Evento` | não faz nada | regras próprias; lança `RequisicaoInvalidaException` (vira `400`) |

O núcleo chama `validarAplicacao()` ao criar e ao editar, antes de gravar. No AllGenda: `Disciplina` (código, professor e semestre obrigatórios), `Aula` (tópico e local opcionais) e `Avaliacao` (tipo e peso opcional, mais `diasAteAvaliacao(hoje)`).

Os services do núcleo recebem a entidade pronta (`GrupoService.criar(Grupo)`, `EncontroService.criar(Encontro, grupoId)`); quem cria o objeto concreto (`new Disciplina()`) é o controller da aplicação. Para editar, o controller chama `buscarParaEdicao(id)` (404 e só o dono), altera os campos do objeto e chama `atualizar(...)`, que valida e grava.

### 2. Recomendações

`Recomendador` (núcleo) é uma classe abstrata com o fluxo fixo: confere o acesso, reúne os dados do grupo (`ContextoDeRecomendacao`: grupo, encontro em destaque, encontros, eventos, hoje, se a pessoa é dona, a recorrência, quem está perguntando e em quais encontros essa pessoa já anotou), chama o gancho `gerar(contexto)` e limpa o resultado (sem nulos, no máximo 4). A aplicação sobrescreve só `gerar()`.

No AllGenda, `RecomendadorAllGenda` tem quatro regras, nesta ordem: avaliação próxima (até 14 dias), anotar a aula (a aula em destaque já passou e **quem pergunta** ainda não anotou nela; só informa), revisar a última aula com anotações e abrir a próxima aula (o dono vê a da recorrência que ainda não criou, até 7 dias à frente). Cada uma devolve uma `Recomendacao` com um texto e uma `AcaoSugerida` (perguntar ao assistente, abrir encontro ou nenhuma). Endpoint: `GET /api/disciplinas/{id}/recomendacoes?aulaId=`.

### 3. Assistente de IA

`AssistenteBase` (núcleo) é uma classe abstrata com o fluxo fixo: confere o acesso, aplica o limite de perguntas, **tira as anotações privadas antes de qualquer gancho**, recorta o material pelo **período** escolhido, monta o material do grupo (texto e imagens, com limites), protege contra injeção de prompt e chama o modelo. Três ganchos:

- `instrucoes(grupo, destaque)` (obrigatório): quem o assistente é. O núcleo sempre acrescenta depois as instruções fixas sobre o material.
- `janelaPadrao(grupo)` (opcional; o padrão é todo o material): o período do material quando a pessoa não escolhe um na pergunta.
- `selecionarContexto(contexto)` (opcional; o padrão devolve tudo): a subclasse pode tirar ou reordenar itens, nunca acrescentar (o núcleo descarta o que não estava no contexto).

**O período (`JanelaDoMaterial`).** Cada pergunta pode trazer uma janela: as últimas N semanas (de 1 a 52, contadas a partir de hoje) ou todo o material. Sem janela na pergunta, vale `janelaPadrao(grupo)`. O núcleo aplica o recorte depois de tirar as privadas e antes de `selecionarContexto`, mas o encontro em destaque e os itens em foco na conversa entram sempre. O material diz ao modelo a data de hoje e o período que cobre. O front só mostra a escolha do período nas aplicações que pedem (`assistenteJanela` na configuração).

No AllGenda, `AssistenteTutor` herda de `AssistenteBase` e só escreve a persona de tutor de estudos.

## Recorrência

Uma disciplina pode ter um horário fixo (`Recorrencia`: dias da semana, horário, período e frequência semanal ou quinzenal). As aulas dessa recorrência são **virtuais**: o front as calcula, e elas só passam a existir no back-end quando o **dono** as cria (`POST /api/aulas`). A regra de "tem aula neste dia?" está no núcleo (`Recorrencia.ocorreEm(data)`) e igual no front (`frontend/app/utils/recorrencia.ts`); na frequência quinzenal, só as semanas pares, contadas a partir do domingo da semana da data de início, têm aula.

## Como criar uma aplicação

O RPGenda (mesa de RPG, módulo `rpgenda/`) é a segunda aplicação e o **modelo a seguir**; o TatameBook (turmas de artes marciais, módulo `tatamebook/`), a terceira, foi feito assim. Uma aplicação nova deve repetir a mesma estrutura, os mesmos nomes de pacotes e o mesmo padrão de testes, trocando só o que é do domínio dela. Quando ficar em dúvida, abra o `rpgenda/` ao lado do `allgenda/` e do `tatamebook/` e veja onde eles diferem: esse é o espaço da aplicação. Nenhuma das duas novas aplicações precisou mudar uma linha do núcleo.

| | AllGenda | RPGenda | TatameBook |
|---|---|---|---|
| Grupo / encontro / evento | Disciplina / Aula / Avaliação | Campanha / Sessão / Sessão especial | Turma / Treino / EventoTatame |
| Dono / participante | dono / colega | mestre / jogador | professor / aluno |
| Campos | código, professor, semestre / tópico, local / tipo, peso | sistema, tema / título, modalidade, arco / tipo, duração estimada | modalidade, nível, semanas padrão do assistente / tema (vazio: "Treino"), tipo, local / tipo, local |
| Ganchos dos tipos | `rotulo()` «código · nome», `resumo()` o tópico | `rotulo()` padrão, `resumo()` «título · arco» | `rotulo()` «modalidade · nome», `resumo()` «tipo · tema» |
| Recomendações | `RecomendadorAllGenda` (prova próxima, anotar, revisar, abrir aula) | `RecomendadorMesaRpg` (relembrar a sessão, abrir a sessão, anotar, resumir o arco) | `RecomendadorTatameBook` (evento próximo, tema repetido, anotar o treino, criar o treino) |
| Assistente | `AssistenteTutor` (tutor de estudos; não usa `selecionarContexto`) | `AssistenteCronista` (cronista; `selecionarContexto` filtra **por assunto**: só o arco em foco) | `AssistenteParceiroDeTreino` (parceiro de treino; `janelaPadrao` é o período **da turma**, as últimas N semanas, e o aluno escolhe outro em cada pergunta) |
| Rotas | `/api/disciplinas`, `/api/aulas`, `/api/avaliacoes` | `/api/campanhas`, `/api/sessoes`, `/api/sessoes-especiais` | `/api/turmas`, `/api/treinos`, `/api/eventos` |
| Portas (API / front) | 8080 / 3000 | 8081 / 3001 | 8082 / 3002 |
| Banco | `allgenda` | `rpgenda` (mesmo PostgreSQL) | `tatamebook` (mesmo PostgreSQL) |

Um limite conhecido: a participação de uma pessoa num grupo (`Participacao`) é do núcleo e não é um ponto variável, porque quem a cria é o próprio núcleo (ao criar o grupo e ao aceitar um convite). Um dado por pessoa e por grupo, como a faixa de cada aluno no TatameBook, exigiria uma entidade própria da aplicação ou um novo ponto variável no núcleo.

### Back-end

1. **Módulo Maven** irmão de `allgenda/`: copie o `pom.xml` (ele depende de `framework`), liste o módulo no `pom.xml` da raiz, crie a classe `@SpringBootApplication` no pacote `com.allgenda` (assim ela varre o núcleo e a aplicação) e um `application.properties` com porta e banco próprios (um banco por aplicação, no mesmo PostgreSQL). Os pacotes ficam em `com.allgenda.aplicacao.<nome>`.
2. **Modelo:** subclasses de `Grupo`, `Encontro` e, se precisar, `Evento`, com os campos próprios e os ganchos `rotulo()`, `resumo()` e `validarAplicacao()`. Toda aplicação precisa de uma **necessidade real** para cada ponto variável: não crie um gancho só para ter o que preencher.
3. **Recomendações:** uma subclasse de `Recomendador` que sobrescreve só `gerar(contexto)`.
4. **Assistente:** uma subclasse de `AssistenteBase` com a persona (`instrucoes`) e, se a aplicação precisar, `janelaPadrao` e `selecionarContexto`.
5. **Rotas da aplicação:** controllers, DTOs e mappers que criam e editam o objeto concreto, chamando os services do núcleo, mais os controllers do assistente e das recomendações. As rotas genéricas já vêm prontas no núcleo: `/api/grupos/{id}/participantes|convites|recorrencia|anotacoes/colegas`, `/api/anotacoes`, `/api/tags`, `/api/encontros/{id}/imagens`, `/api/convites`, `/api/recorrencias`.
6. **Testes:** uma classe base de integração (como `IntegracaoRpgenda`), um teste por controller, um teste unitário das regras do recomendador e um dos ganchos opcionais do assistente, se houver.

Nada no núcleo muda.

### Front-end

O front é um só para todas as aplicações. Uma aplicação nova entra com **um arquivo** `frontend/app/config/aplicacoes/<nome>.ts` (copie o `rpgenda.ts`) e uma linha em `frontend/app/config/aplicacoes/index.ts`. A configuração diz:

- `termos`: como a aplicação chama grupo, encontro, evento, dono e participante (todos os textos usam isso).
- `generos`: o gênero de grupo, encontro e evento (`'f'` ou `'m'`). Os textos das telas pegam os artigos e as concordâncias em `useAplicacao().g` (`utils/genero.ts`): "a aula" e "o treino", "Nenhuma sessão cadastrada" e "Nenhum treino cadastrado" saem do mesmo texto. Um texto novo nas telas nunca escreve "da", "uma" ou "cadastrada" fixos junto de um termo.
- `camposDoGrupo`, `camposDoEncontro` e `camposDoEvento`: os campos próprios (texto, número ou seleção; obrigatório ou não; limites). Os formulários e as listas são montados a partir deles. Em `camposDoEncontro`, o campo com `titulo: true` é o que dá nome ao encontro.
- `api`: o nome das rotas (`/api/disciplinas` → `/api/campanhas`) e dos campos (`disciplinaId` → `campanhaId`). Por dentro o front fala o "dialeto do AllGenda"; a tradução acontece numa borda só (`plugins/axios.ts` e `utils/apiDaAplicacao.ts`).
- `textos`, `rotuloDoGrupo`, `identidade` (paleta de cores, ícone), `portas`.

Para rodar, `NUXT_PUBLIC_APLICACAO=<nome>` escolhe a configuração (veja as tarefas `mise run <nome>:frontend` no `mise.toml`).

## Sobre os outros arquivos desta pasta

`diagrama-de-classes.md`, `img/` e `ROTEIRO-REFATORACAO.md` descrevem a **versão anterior** do desenho (com política de acesso por ações, fábricas e registro de tipos, que foram retirados). Servem só como histórico, até os diagramas serem refeitos.
