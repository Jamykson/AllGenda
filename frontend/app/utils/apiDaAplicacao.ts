import type { AplicacaoConfig } from '~/config/aplicacao'

// Tradução entre o dialeto do front (disciplinaId, /api/aulas...) e o da API da aplicação (campanhaId,
// /api/sessoes...), feita numa borda só: o interceptor do axios (plugins/axios.ts) e o assistente (SSE).
// Para o AllGenda os mapas são vazios e nada muda.

/** "/api/aulas/123?x=1" -> "/api/sessoes/123?x=1" (só o prefixo conta, e inteiro: /api/aulas não pega /api/aulasX) */
export function traduzirRota(aplicacao: AplicacaoConfig, url: string): string {
  for (const [doFront, daApi] of Object.entries(aplicacao.api.rotas)) {
    if (url === doFront || url.startsWith(`${doFront}/`) || url.startsWith(`${doFront}?`)) {
      return daApi + url.slice(doFront.length)
    }
  }
  return url
}

function ehObjetoSimples(valor: unknown): valor is Record<string, unknown> {
  return typeof valor === 'object' && valor !== null && Object.getPrototypeOf(valor) === Object.prototype
}

/** renomeia as chaves de objetos e listas (JSON); Blob, FormData e o resto passam como estão */
export function renomearCampos<T>(dados: T, mapa: Record<string, string>): T {
  if (Object.keys(mapa).length === 0) return dados
  if (Array.isArray(dados)) return dados.map(item => renomearCampos(item, mapa)) as T
  if (!ehObjetoSimples(dados)) return dados
  return Object.fromEntries(
    Object.entries(dados).map(([chave, valor]) => [mapa[chave] ?? chave, renomearCampos(valor, mapa)])
  ) as T
}

/** do front para a API: disciplinaId -> campanhaId */
export function camposParaAApi(aplicacao: AplicacaoConfig) {
  return aplicacao.api.campos
}

/** da API para o front: campanhaId -> disciplinaId */
export function camposParaOFront(aplicacao: AplicacaoConfig) {
  return Object.fromEntries(Object.entries(aplicacao.api.campos).map(([front, api]) => [api, front]))
}
