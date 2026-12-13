import type { AplicacaoConfig, TermosDaAplicacao } from '~/config/aplicacao'
import { escolherAplicacao } from '~/config/aplicacoes'

type Maiuscula<T extends string> = Capitalize<T>
// os termos em minúsculas e também com a inicial maiúscula: grupo/Grupo, grupos/Grupos...
export type TermosComMaiusculas = TermosDaAplicacao & { [K in keyof TermosDaAplicacao as Maiuscula<K>]: string }

function comMaiusculas(termos: TermosDaAplicacao): TermosComMaiusculas {
  const resultado: Record<string, string> = { ...termos }
  for (const [chave, valor] of Object.entries(termos)) {
    resultado[chave.charAt(0).toUpperCase() + chave.slice(1)] = valor.charAt(0).toUpperCase() + valor.slice(1)
  }
  return resultado as unknown as TermosComMaiusculas
}

/**
 * A aplicação que este front está exibindo (AllGenda, RPGenda...), escolhida por NUXT_PUBLIC_APLICACAO.
 * Tudo o que muda de uma aplicação para outra vem daqui: `termos` (disciplina/campanha...), os campos
 * exclusivos, os textos e a identidade visual. Veja config/aplicacao.ts.
 *
 * Uso: const { aplicacao, termos, corPadrao } = useAplicacao()   // termos.grupo, termos.Encontros...
 */
export function useAplicacao() {
  const aplicacao: AplicacaoConfig = escolherAplicacao(useRuntimeConfig().public.aplicacao as string | undefined)
  const termos = comMaiusculas(aplicacao.termos)
  // a cor que um grupo tem enquanto a pessoa não escolhe outra: a primeira da paleta da aplicação
  const corPadrao = aplicacao.identidade.paletaDeCores[0] ?? '#2563eb'
  return { aplicacao, termos, corPadrao }
}
