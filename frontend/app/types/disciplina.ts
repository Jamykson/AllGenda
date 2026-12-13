// Os campos exclusivos de cada aplicação (código, professor e semestre no AllGenda; sistema e tema no RPGenda)
// vêm do config da aplicação (config/aplicacoes/*.ts): por isso o índice aberto. Os três declarados abaixo são
// os do AllGenda, mantidos só para a leitura do código.
export interface Disciplina {
  [campoDaAplicacao: string]: unknown

  id: string

  nome: string

  descricao?: string | null

  codigo?: string

  professor?: string

  semestre?: string

  // como a disciplina é mostrada: "código · nome" (vem do backend)
  rotulo?: string

  cor?: string

  icone?: string

  horarios?: Horario[]

}

// Participante aceito da disciplina (GET /api/grupos/{id}/participantes).
// anotacoes conta só as anotações do grupo dele: as privadas não entram na conta.
export interface Participante {
  usuarioId: string
  nome: string
  papel: 'DONO' | 'MEMBRO'
  anotacoes: number
}

export interface NovaDisciplina {
  nome: string
  descricao: string
  // os campos exclusivos da aplicação, em texto (veja config/aplicacoes/*.ts)
  campos: Record<string, string>
  cor: string
  icone: string
  horario?: HorarioRecorrente
}

// o que o dono edita na disciplina (PATCH /api/disciplinas/{id}): a descrição e os campos da aplicação
export interface DadosEditaveisDaDisciplina {
  descricao: string
  campos: Record<string, string>
}

export type FrequenciaRecorrencia = 'SEMANAL' | 'QUINZENAL'

export interface HorarioRecorrente {
  dias: number[]
  horaInicio: string
  horaFim: string
  dataInicio: string
  dataFim: string
  frequencia?: FrequenciaRecorrencia
}



export interface Horario {

  id?: string

  disciplinaId?: string

  diasSemana: string[]

  horaInicio: string

  horaFim: string

  dataInicio: string

  dataFim: string

}