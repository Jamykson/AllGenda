import type { Disciplina } from '~/types/disciplina'

/**
 * Como o grupo (disciplina, campanha...) aparece nos calendários e listas. Quem decide é a aplicação:
 * "código · nome" no AllGenda, só o nome no RPGenda (config/aplicacoes/*.ts, rotuloDoGrupo). O nome é o da
 * lista do front (o apelido local, quando existe); o backend devolve o mesmo formato em "rotulo", mas com o
 * nome dele.
 */
export function rotuloDaDisciplina(disciplina: Pick<Disciplina, 'nome'> & Record<string, unknown>) {
  return useAplicacao().aplicacao.rotuloDoGrupo(disciplina)
}
