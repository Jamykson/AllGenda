import type { AplicacaoConfig } from '../aplicacao'
import { allgenda } from './allgenda'
import { rpgenda } from './rpgenda'
import { tatamebook } from './tatamebook'

// Todas as aplicações que este front sabe exibir. Uma aplicação nova entra aqui com uma linha (veja
// docs/framework/README.md, "Como criar uma aplicação").
export const aplicacoes: Record<string, AplicacaoConfig> = {
  allgenda,
  rpgenda,
  tatamebook
}

export const APLICACAO_PADRAO = 'allgenda'

// escolhe a configuração pelo id (NUXT_PUBLIC_APLICACAO); um id desconhecido é erro de configuração, não um
// silêncio que mostraria a aplicação errada
export function escolherAplicacao(id: string | undefined): AplicacaoConfig {
  const escolhida = aplicacoes[id || APLICACAO_PADRAO]
  if (!escolhida) {
    throw new Error(`Aplicação desconhecida: "${id}". Use uma destas em NUXT_PUBLIC_APLICACAO: ${Object.keys(aplicacoes).join(', ')}.`)
  }
  return escolhida
}
