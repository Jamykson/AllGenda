# O framework do AllGenda

O back-end é um framework de **gestão colaborativa de encontros e conteúdo por grupos**, e o AllGenda é a primeira aplicação feita em cima dele. O Maven tem dois módulos: `framework/` (o núcleo, uma biblioteca) e `allgenda/` (a aplicação, que depende do núcleo). Cada um tem o seu pacote:

- `com.allgenda.framework`: o núcleo, com a parte que **não muda** de uma aplicação para outra.
- `com.allgenda.aplicacao.allgenda`: o AllGenda, com a parte que **muda**.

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

No AllGenda, `RecomendadorAllGenda` tem quatro regras, nesta ordem: avaliação próxima (até 14 dias), anotar a aula (a aula em destaque já passou e **quem pergunta** ainda não anotou nela; só informa), revisar a última aula com anotações e abrir a próxima aula (o dono vê a da recorrência que ainda não criou, até 7 dias à frente). Cada uma devolve uma `Recomendacao` com um texto e uma `AcaoSugerida` (perguntar ao assistente, abrir encontro, criar anotação ou nenhuma). Endpoint: `GET /api/disciplinas/{id}/recomendacoes?aulaId=`.

### 3. Assistente de IA

`AssistenteBase` (núcleo) é uma classe abstrata com o fluxo fixo: confere o acesso, aplica o limite de perguntas, **tira as anotações privadas antes de qualquer gancho**, monta o material do grupo (texto e imagens, com limites), protege contra injeção de prompt e chama o modelo. Dois ganchos:

- `instrucoes(grupo, destaque)` (obrigatório): quem o assistente é. O núcleo sempre acrescenta depois as instruções fixas sobre o material.
- `selecionarContexto(contexto)` (opcional; o padrão devolve tudo): a subclasse pode tirar ou reordenar itens, nunca acrescentar (o núcleo descarta o que não estava no contexto).

No AllGenda, `AssistenteTutor` herda de `AssistenteBase` e só escreve a persona de tutor de estudos.

## Recorrência

Uma disciplina pode ter um horário fixo (`Recorrencia`: dias da semana, horário, período e frequência semanal ou quinzenal). As aulas dessa recorrência são **virtuais**: o front as calcula, e elas só passam a existir no back-end quando o **dono** as cria (`POST /api/aulas`). A regra de "tem aula neste dia?" está no núcleo (`Recorrencia.ocorreEm(data)`) e igual no front (`frontend/app/utils/recorrencia.ts`); na frequência quinzenal, só as semanas pares, contadas a partir do domingo da semana da data de início, têm aula.

## Como fazer outra aplicação (por exemplo, uma mesa de RPG)

0. Um módulo Maven novo, irmão de `allgenda/`: copie o `pom.xml` do `allgenda` (ele depende de `framework`), liste o módulo no `pom.xml` da raiz, crie a classe `@SpringBootApplication` no pacote `com.allgenda` (assim ela varre o núcleo e a aplicação) e um `application.properties` com o banco próprio. Os pacotes da aplicação ficam em `com.allgenda.aplicacao.<nome>`.
1. Subclasses de `Grupo` (a campanha), `Encontro` (a sessão) e, se precisar, `Evento`, com os campos próprios e os ganchos `rotulo()`, `resumo()` e `validarAplicacao()`.
2. Uma subclasse de `AssistenteBase` com a persona (por exemplo, um mestre de jogo) e uma de `Recomendador` com as regras da aplicação.
3. Os controllers, DTOs e mappers das rotas que criam e editam o objeto concreto (`/api/disciplinas`, `/api/aulas`…), que chamam os services do núcleo. Os controllers genéricos já vêm prontos no núcleo, com rotas neutras: `/api/grupos/{id}/participantes|convites|recorrencia|anotacoes/colegas`, `/api/anotacoes`, `/api/tags`, `/api/encontros/{id}/imagens`, `/api/convites`, `/api/recorrencias`. Uma segunda aplicação os reaproveita sem copiar nada.

Nada no núcleo muda.

## Sobre os outros arquivos desta pasta

`diagrama-de-classes.md`, `img/` e `ROTEIRO-REFATORACAO.md` descrevem a **versão anterior** do desenho (com política de acesso por ações, fábricas e registro de tipos, que foram retirados). Servem só como histórico, até os diagramas serem refeitos.
