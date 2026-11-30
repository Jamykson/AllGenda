import type { Recomendacao } from '~/types/recomendacao'

export function useRecomendacoes() {
  const { $api } = useNuxtApp()

  // aulaId é a aula da página em que a pessoa está (opcional)
  async function listar(disciplinaId: string, aulaId?: string | null) {
    const { data } = await $api.get<Recomendacao[]>(`/api/disciplinas/${disciplinaId}/recomendacoes`, {
      params: aulaId ? { aulaId } : undefined
    })
    return data
  }

  return { listar }
}
