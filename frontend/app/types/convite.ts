export interface Convite {
  id: string
  grupoId: string
  grupoNome: string
  usuarioId: string
  usuarioNome: string
  papel: 'DONO' | 'MEMBRO'
  status: 'PENDENTE' | 'ACEITO' | 'RECUSADO'
}
