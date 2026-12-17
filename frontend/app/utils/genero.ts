// As palavras que concordam com os termos da aplicação (grupo, encontro, evento). Os textos das telas não
// escrevem "da", "uma" ou "Nova" fixos antes de um termo: pegam a forma certa aqui, pelo gênero que a
// configuração da aplicação declara (config/aplicacao.ts, `generos`). Assim "a aula"/"o treino",
// "Nenhuma sessão cadastrada"/"Nenhum evento cadastrado" saem do mesmo texto.
//
// Uso: const { termos, g } = useAplicacao()
//      `Não foi possível salvar ${g.encontro.a} ${termos.encontro}.`       -> "a aula" / "o treino"
//      `${g.encontro.Nenhuma} ${termos.encontro} cadastrad${g.encontro.fim}` -> "Nenhuma aula cadastrada" / "Nenhum treino cadastrado"

export type Genero = 'f' | 'm'

export interface Flexoes {
  a: string // a / o
  A: string // A / O
  as: string // as / os
  As: string // As / Os
  aos: string // às / aos
  da: string // da / do
  na: string // na / no
  nela: string // nela / nele
  uma: string // uma / um
  esta: string // esta / este
  Esta: string // Esta / Este
  desta: string // desta / deste
  nesta: string // nesta / neste
  Nova: string // Nova / Novo
  Nenhuma: string // Nenhuma / Nenhum
  todas: string // todas / todos
  Todas: string // Todas / Todos
  Proximas: string // Próximas / Próximos
  Ela: string // Ela / Ele
  sua: string // sua / seu
  suas: string // suas / seus
  fim: string // a terminação de adjetivos e particípios: cadastrad[a|o], futur[a|o]
}

const FEMININO: Flexoes = {
  a: 'a', A: 'A', as: 'as', As: 'As', aos: 'às', da: 'da', na: 'na', nela: 'nela', uma: 'uma', esta: 'esta', Esta: 'Esta',
  desta: 'desta', nesta: 'nesta', Nova: 'Nova', Nenhuma: 'Nenhuma', todas: 'todas', Todas: 'Todas', Proximas: 'Próximas',
  Ela: 'Ela', sua: 'sua', suas: 'suas', fim: 'a'
}

const MASCULINO: Flexoes = {
  a: 'o', A: 'O', as: 'os', As: 'Os', aos: 'aos', da: 'do', na: 'no', nela: 'nele', uma: 'um', esta: 'este', Esta: 'Este',
  desta: 'deste', nesta: 'neste', Nova: 'Novo', Nenhuma: 'Nenhum', todas: 'todos', Todas: 'Todos', Proximas: 'Próximos',
  Ela: 'Ele', sua: 'seu', suas: 'seus', fim: 'o'
}

export function flexoes(genero: Genero): Flexoes {
  return genero === 'm' ? MASCULINO : FEMININO
}
