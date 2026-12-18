// O que muda de uma aplicação para outra no front. O front é um só (o mesmo Nuxt): cada aplicação do
// framework (AllGenda, RPGenda...) é descrita por UM arquivo em config/aplicacoes/, escolhido pela variável
// NUXT_PUBLIC_APLICACAO. Telas, componentes e composables não conhecem "disciplina" nem "campanha" como
// nomes fixos: eles leem este objeto (useAplicacao()).
//
// Convenção interna: o código do front fala o "dialeto" do AllGenda (disciplinaId, aulas...) por ser o mais
// antigo; o que a aplicação chama de outra coisa (campanha, sessão) é traduzido na borda, pela seção `api`.

import type { Genero } from '~/utils/genero'

// Os três conceitos do núcleo, nos nomes da aplicação. Todos em minúsculas e no singular/plural; as formas
// com inicial maiúscula (Grupo, Grupos...) são geradas por useAplicacao(). O gênero de cada um vai em
// `generos` (AplicacaoConfig): os artigos e as concordâncias dos textos (a/o, da/do, cadastrada/cadastrado)
// vêm de utils/genero.ts.
export interface TermosDaAplicacao {
  grupo: string // AllGenda: disciplina
  grupos: string
  encontro: string // aula
  encontros: string
  evento: string // avaliação
  eventos: string
  // quem manda no grupo (só ele cria encontros e eventos e convida) e as demais pessoas do grupo
  dono: string // AllGenda: dono; RPGenda: mestre
  participante: string // colega; jogador
  participantes: string
  // como o menu e as frases chamam os eventos, quando é mais específico que "avaliações"
  eventosEmLista: string // "provas e entregas"
}

export interface OpcaoDeCampo {
  valor: string
  rotulo: string
}

// Um campo de formulário exclusivo da aplicação (os que o núcleo não tem). As telas montam formulários,
// listas e validações a partir destas descrições.
export interface CampoDaAplicacao {
  chave: string // nome do campo no JSON da API e no objeto do front
  rotulo: string
  // como o campo é citado numa frase ("Informe o código..."): artigo e nome
  artigo: 'o' | 'a'
  nome: string
  tipo: 'texto' | 'numero' | 'selecao'
  obrigatorio: boolean
  maximo?: number // texto: máximo de caracteres
  minimo?: number // número: menor valor
  limite?: number // número: maior valor
  sufixo?: string // número: unidade mostrada ao lado ("%", "h")
  erroNumero?: string // número: mensagem quando o valor não é um inteiro entre minimo e limite
  placeholder?: string
  opcoes?: OpcaoDeCampo[] // seleção
  // encontro: o campo que dá nome ao encontro nas listas (só um por aplicação)
  titulo?: boolean
}

export interface AplicacaoConfig {
  id: string
  nome: string // nome da marca: "AllGenda"
  subtitulo: string // frase curta sob a marca, na barra lateral
  termos: TermosDaAplicacao
  // o gênero de cada termo: 'f' (a disciplina, a campanha) ou 'm' (o treino, o evento)
  generos: { grupo: Genero, encontro: Genero, evento: Genero }

  // portas de desenvolvimento: a do back-end da aplicação e a deste front (cada aplicação sobe a sua, e as
  // duas podem rodar ao mesmo tempo)
  portas: { api: number, front: number }

  // Tradução entre o dialeto do front e o da API da aplicação (veja utils/apiDaAplicacao.ts).
  // rotas: prefixo usado pelo front -> prefixo da API. campos: nome no front -> nome na API.
  // Vazios quando a API usa os mesmos nomes do front (o caso do AllGenda).
  api: {
    rotas: Record<string, string>
    campos: Record<string, string>
  }

  // campos exclusivos do grupo, dos encontros e dos eventos (além dos que todos têm)
  camposDoGrupo: CampoDaAplicacao[]
  camposDoEncontro: CampoDaAplicacao[]
  camposDoEvento: CampoDaAplicacao[]

  // como o grupo aparece em listas e calendários ("código · nome" no AllGenda; só o nome no RPGenda)
  rotuloDoGrupo: (grupo: { nome: string } & Record<string, unknown>) => string

  textos: {
    // frase sob "Nova <grupo>" no formulário de criação
    criarGrupoSubtitulo: string
    placeholderDoNome: string
    placeholderDaDescricao: string
    // frase da página dos eventos e exemplo de descrição de um evento
    eventosSubtitulo: string
    placeholderDoEvento: string
    // nome do assistente e as perguntas prontas dele
    assistente: string
    assistenteSugestoes: { rotulo: string, pergunta: string }[]
  }

  // O período do material do assistente, que a pessoa escolhe em cada pergunta (opcional; sem ele, o painel não
  // mostra a escolha e vale sempre o padrão da aplicação). "padrao" é o rótulo da opção que deixa o back-end usar
  // o padrão da aplicação; "opcoes", as quantidades de semanas oferecidas (de 1 a 52). "Todo o material" sempre aparece.
  assistenteJanela?: {
    padrao: string
    opcoes: number[]
  }

  // Identidade visual do grupo. A personalização (cor, ícone, apelido) é local, no navegador; aqui ficam as
  // cores oferecidas, a primeira delas é a cor inicial, e o emoji inicial.
  identidade: {
    paletaDeCores: string[]
    iconePadrao: string
  }
}
