import type { Disciplina } from '~/types/disciplina'

/**
 * Como a disciplina aparece nos calendários e listas: "código · nome". O nome é o da lista do front
 * (o apelido local, quando existe); o backend devolve o mesmo formato em "rotulo", mas com o nome dele.
 */
export function rotuloDaDisciplina(disciplina: Pick<Disciplina, 'nome' | 'codigo'>) {
  return disciplina.codigo ? `${disciplina.codigo} · ${disciplina.nome}` : disciplina.nome
}
