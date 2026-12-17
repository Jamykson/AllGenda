import type { AplicacaoConfig } from '../aplicacao'

// O RPGenda: mesa de RPG. Grupo = campanha, encontro = sessão, evento = sessão especial, dono = mestre.
// A API dele (módulo rpgenda, porta 8081) usa os nomes próprios; o front continua falando o dialeto do
// AllGenda por dentro e a tradução em "api" converte rotas e campos na borda (plugins/axios.ts).
export const rpgenda: AplicacaoConfig = {
  id: 'rpgenda',
  nome: 'RPGenda',
  subtitulo: 'Mesa de RPG',
  termos: {
    grupo: 'campanha',
    grupos: 'campanhas',
    encontro: 'sessão',
    encontros: 'sessões',
    evento: 'sessão especial',
    eventos: 'sessões especiais',
    dono: 'mestre',
    participante: 'jogador',
    participantes: 'jogadores',
    eventosEmLista: 'sessões especiais'
  },
  generos: { grupo: 'f', encontro: 'f', evento: 'f' },

  // 3001 para o RPGenda abrir ao lado do AllGenda (3000) sem disputar a porta
  portas: { api: 8081, front: 3001 },

  api: {
    rotas: {
      '/api/disciplinas': '/api/campanhas',
      '/api/aulas': '/api/sessoes',
      '/api/avaliacoes': '/api/sessoes-especiais'
    },
    campos: {
      disciplinaId: 'campanhaId',
      disciplinaNome: 'campanhaNome',
      aulaId: 'sessaoId'
    }
  },

  camposDoGrupo: [
    { chave: 'sistema', rotulo: 'Sistema', artigo: 'o', nome: 'sistema', tipo: 'texto', obrigatorio: true, maximo: 100, placeholder: 'Ex.: D&D 5e, Tormenta20, Call of Cthulhu' },
    { chave: 'tema', rotulo: 'Tema', artigo: 'o', nome: 'tema', tipo: 'texto', obrigatorio: true, maximo: 150, placeholder: 'Ex.: Fantasia sombria, investigação, ficção científica' }
  ],

  camposDoEncontro: [
    { chave: 'titulo', rotulo: 'Título', artigo: 'o', nome: 'título', tipo: 'texto', obrigatorio: true, maximo: 150, placeholder: 'Título da sessão', titulo: true },
    {
      chave: 'modalidade',
      rotulo: 'Modalidade',
      artigo: 'a',
      nome: 'modalidade',
      tipo: 'selecao',
      obrigatorio: true,
      opcoes: [{ valor: 'PRESENCIAL', rotulo: 'Presencial' }, { valor: 'ONLINE', rotulo: 'Online' }]
    },
    { chave: 'arco', rotulo: 'Arco', artigo: 'o', nome: 'arco', tipo: 'texto', obrigatorio: true, maximo: 100, placeholder: 'Ex.: A queda de Valdora' }
  ],

  camposDoEvento: [
    {
      chave: 'tipo',
      rotulo: 'Tipo',
      artigo: 'o',
      nome: 'tipo',
      tipo: 'selecao',
      obrigatorio: true,
      opcoes: [
        { valor: 'ONE_SHOT', rotulo: 'One-shot' },
        { valor: 'SESSAO_ZERO', rotulo: 'Sessão zero' },
        { valor: 'LUTA_COM_BOSS', rotulo: 'Luta com boss' },
        { valor: 'FINAL_DE_CAMPANHA', rotulo: 'Final de campanha' },
        { valor: 'FINAL_DE_ARCO', rotulo: 'Final de arco' }
      ]
    },
    {
      chave: 'duracaoEstimadaHoras',
      rotulo: 'Duração estimada em horas (opcional)',
      artigo: 'a',
      nome: 'duração estimada',
      tipo: 'numero',
      obrigatorio: false,
      minimo: 1,
      limite: 24,
      sufixo: 'h',
      erroNumero: 'A duração deve ser um número inteiro de 1 a 24 horas.',
      placeholder: 'Ex.: 4'
    }
  ],

  // a campanha é mostrada só pelo nome
  rotuloDoGrupo: grupo => grupo.nome,

  textos: {
    criarGrupoSubtitulo: 'Defina os detalhes para organizar as sessões da mesa.',
    placeholderDoNome: 'Ex.: A Maldição de Strahd',
    placeholderDaDescricao: 'Ex.: Campanha de terror gótico, às sextas à noite',
    eventosSubtitulo: 'Organize as sessões especiais e acompanhe as próximas datas.',
    placeholderDoEvento: 'Ex.: Confronto final com o dragão',
    assistente: 'Cronista',
    assistenteSugestoes: [
      { rotulo: 'Resumir a sessão', pergunta: 'Faça um resumo da sessão.' },
      { rotulo: 'Resumir o arco', pergunta: 'Faça um resumo do arco atual, com os acontecimentos principais na ordem em que aconteceram.' },
      { rotulo: 'Personagens e ganchos', pergunta: 'Liste os personagens importantes que apareceram e os ganchos de história que ficaram em aberto.' }
    ]
  },

  identidade: {
    paletaDeCores: ['#7c3aed', '#b91c1c', '#b45309', '#15803d', '#0e7490', '#1d4ed8', '#be185d', '#292524'],
    iconePadrao: '🎲'
  }
}
