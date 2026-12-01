export type TipoAvaliacao = 'PROVA' | 'ENTREGA'

export interface Avaliacao {
  id: string
  descricao: string
  data: string
  tipo: TipoAvaliacao
  disciplinaId: string
  disciplinaNome: string
  peso?: number | null // 0 a 100; opcional
}

export interface NovaAvaliacao {
  disciplinaId: string
  descricao: string
  data: string
  tipo: TipoAvaliacao
  peso?: number | null
}
