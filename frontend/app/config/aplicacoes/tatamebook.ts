import type { AplicacaoConfig } from '../aplicacao'

// O TatameBook: turmas de artes marciais. Grupo = turma, encontro = treino, evento = evento, dono = professor.
// "Treino" e "evento" são masculinos: os textos das telas concordam com eles pelos `generos` (utils/genero.ts).
// A API dele (módulo tatamebook, porta 8082) usa os nomes próprios; o front continua falando o dialeto do
// AllGenda por dentro, e a tradução em "api" converte rotas e campos na borda (plugins/axios.ts).
export const tatamebook: AplicacaoConfig = {
  id: 'tatamebook',
  nome: 'TatameBook',
  subtitulo: 'Turmas de artes marciais',
  termos: {
    grupo: 'turma',
    grupos: 'turmas',
    encontro: 'treino',
    encontros: 'treinos',
    evento: 'evento',
    eventos: 'eventos',
    dono: 'professor',
    participante: 'aluno',
    participantes: 'alunos',
    eventosEmLista: 'eventos'
  },
  generos: { grupo: 'f', encontro: 'm', evento: 'm' },

  // 3002 para o TatameBook abrir ao lado do AllGenda (3000) e do RPGenda (3001) sem disputar a porta
  portas: { api: 8082, front: 3002 },

  api: {
    rotas: {
      '/api/disciplinas': '/api/turmas',
      '/api/aulas': '/api/treinos',
      '/api/avaliacoes': '/api/eventos'
    },
    campos: {
      disciplinaId: 'turmaId',
      disciplinaNome: 'turmaNome',
      aulaId: 'treinoId'
    }
  },

  camposDoGrupo: [
    {
      chave: 'modalidade',
      rotulo: 'Modalidade',
      artigo: 'a',
      nome: 'modalidade',
      tipo: 'selecao',
      obrigatorio: true,
      opcoes: [
        { valor: 'JIU_JITSU', rotulo: 'Jiu-jitsu' },
        { valor: 'JUDO', rotulo: 'Judô' },
        { valor: 'KARATE', rotulo: 'Karatê' },
        { valor: 'MUAY_THAI', rotulo: 'Muay thai' },
        { valor: 'TAEKWONDO', rotulo: 'Taekwondo' },
        { valor: 'OUTRA', rotulo: 'Outra' }
      ]
    },
    {
      chave: 'nivel',
      rotulo: 'Nível',
      artigo: 'o',
      nome: 'nível',
      tipo: 'selecao',
      obrigatorio: false,
      opcoes: [
        { valor: 'INICIANTE', rotulo: 'Iniciante' },
        { valor: 'INTERMEDIARIO', rotulo: 'Intermediário' },
        { valor: 'AVANCADO', rotulo: 'Avançado' }
      ]
    },
    {
      chave: 'semanasPadraoDoAssistente',
      rotulo: 'Semanas padrão do parceiro de treino',
      artigo: 'a',
      nome: 'quantidade de semanas',
      tipo: 'numero',
      obrigatorio: false,
      minimo: 1,
      limite: 52,
      sufixo: ' semanas',
      erroNumero: 'As semanas padrão do parceiro de treino devem ser um número inteiro de 1 a 52.',
      placeholder: 'Vazio: todo o material. Ex.: 4 (o aluno pode mudar a cada pergunta)'
    }
  ],

  camposDoEncontro: [
    { chave: 'tema', rotulo: 'Tema', artigo: 'o', nome: 'tema', tipo: 'texto', obrigatorio: false, maximo: 150, placeholder: 'Tema (opcional)', titulo: true },
    {
      chave: 'tipo',
      rotulo: 'Tipo',
      artigo: 'o',
      nome: 'tipo',
      tipo: 'selecao',
      obrigatorio: false,
      opcoes: [
        { valor: 'TECNICA', rotulo: 'Técnica' },
        { valor: 'SPARRING', rotulo: 'Sparring' },
        { valor: 'CONDICIONAMENTO', rotulo: 'Condicionamento' },
        { valor: 'MISTO', rotulo: 'Misto' }
      ]
    },
    { chave: 'local', rotulo: 'Local', artigo: 'o', nome: 'local', tipo: 'texto', obrigatorio: false, maximo: 255, placeholder: 'Local (opcional)' }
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
        { valor: 'EXAME_DE_GRADUACAO', rotulo: 'Exame de graduação' },
        { valor: 'CAMPEONATO', rotulo: 'Campeonato' },
        { valor: 'SEMINARIO', rotulo: 'Seminário' },
        { valor: 'TREINO_ABERTO', rotulo: 'Treino aberto' },
        { valor: 'INTERCAMBIO', rotulo: 'Intercâmbio' },
        { valor: 'FESTIVAL_INTERNO', rotulo: 'Festival interno' },
        { valor: 'APRESENTACAO', rotulo: 'Apresentação' },
        { valor: 'SEM_TREINO', rotulo: 'Dia sem treino' },
        { valor: 'OUTRO', rotulo: 'Outro' }
      ]
    },
    { chave: 'local', rotulo: 'Local (opcional)', artigo: 'o', nome: 'local', tipo: 'texto', obrigatorio: false, maximo: 255, placeholder: 'Ex.: Ginásio municipal' }
  ],

  // a turma aparece como "Jiu-jitsu · Turma da noite", como o rótulo que a API devolve
  rotuloDoGrupo: (grupo) => {
    const modalidade = tatamebook.camposDoGrupo[0]?.opcoes?.find(opcao => opcao.valor === grupo.modalidade)?.rotulo
    return modalidade ? `${modalidade} · ${grupo.nome}` : grupo.nome
  },

  textos: {
    criarGrupoSubtitulo: 'Defina os detalhes para organizar os treinos da turma.',
    placeholderDoNome: 'Ex.: Turma da noite',
    placeholderDaDescricao: 'Ex.: Jiu-jitsu sem kimono, segundas e quartas às 19h',
    eventosSubtitulo: 'Organize os exames, campeonatos e outros eventos da turma e acompanhe as próximas datas.',
    placeholderDoEvento: 'Ex.: Exame de faixa de dezembro',
    assistente: 'Parceiro de treino',
    assistenteSugestoes: [
      { rotulo: 'Resumir o treino', pergunta: 'Faça um resumo do treino, com as técnicas na ordem em que foram passadas.' },
      { rotulo: 'Revisar as técnicas', pergunta: 'Liste as técnicas que a turma registrou, agrupadas por tema, com os pontos principais de cada uma.' },
      { rotulo: 'Preparar para o exame', pergunta: 'Monte um roteiro de revisão das técnicas treinadas para eu me preparar para o próximo exame de graduação.' }
    ]
  },

  // o aluno escolhe, a cada pergunta, de quantas semanas de treinos o parceiro de treino parte
  assistenteJanela: {
    padrao: 'Padrão da turma',
    opcoes: [1, 2, 4, 8, 12, 26, 52]
  },

  identidade: {
    paletaDeCores: ['#991b1b', '#7f1d1d', '#c2410c', '#1e3a8a', '#14532d', '#3f3f46', '#a16207', '#0f172a'],
    iconePadrao: '🥋'
  }
}
