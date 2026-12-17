import type { AplicacaoConfig } from '../aplicacao'

// O AllGenda: organização acadêmica. Grupo = disciplina, encontro = aula, evento = avaliação.
export const allgenda: AplicacaoConfig = {
  id: 'allgenda',
  nome: 'AllGenda',
  subtitulo: 'Organização acadêmica',
  termos: {
    grupo: 'disciplina',
    grupos: 'disciplinas',
    encontro: 'aula',
    encontros: 'aulas',
    evento: 'avaliação',
    eventos: 'avaliações',
    dono: 'dono',
    participante: 'colega',
    participantes: 'colegas',
    eventosEmLista: 'provas e entregas'
  },
  generos: { grupo: 'f', encontro: 'f', evento: 'f' },

  portas: { api: 8080, front: 3000 },

  // a API do AllGenda usa os mesmos nomes do front
  api: { rotas: {}, campos: {} },

  camposDoGrupo: [
    { chave: 'codigo', rotulo: 'Código', artigo: 'o', nome: 'código', tipo: 'texto', obrigatorio: true, maximo: 30, placeholder: 'Ex.: DIM0138' },
    { chave: 'professor', rotulo: 'Professor', artigo: 'o', nome: 'professor', tipo: 'texto', obrigatorio: true, maximo: 150, placeholder: 'Ex.: Profa. Ana' },
    { chave: 'semestre', rotulo: 'Semestre', artigo: 'o', nome: 'semestre', tipo: 'texto', obrigatorio: true, maximo: 20, placeholder: 'Ex.: 2026.2' }
  ],

  camposDoEncontro: [
    { chave: 'topico', rotulo: 'Tópico', artigo: 'o', nome: 'tópico', tipo: 'texto', obrigatorio: false, maximo: 255, placeholder: 'Tópico (opcional)', titulo: true },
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
      opcoes: [{ valor: 'PROVA', rotulo: 'Prova' }, { valor: 'ENTREGA', rotulo: 'Entrega' }]
    },
    { chave: 'peso', rotulo: 'Peso em % (opcional)', artigo: 'o', nome: 'peso', tipo: 'numero', obrigatorio: false, minimo: 0, limite: 100, sufixo: '%', erroNumero: 'O peso deve ser um número inteiro de 0 a 100.', placeholder: 'Ex.: 30' }
  ],

  // "código · nome"; sem código, só o nome
  rotuloDoGrupo: grupo => (grupo.codigo ? `${grupo.codigo} · ${grupo.nome}` : grupo.nome),

  textos: {
    criarGrupoSubtitulo: 'Defina os detalhes para organizar suas aulas.',
    placeholderDoNome: 'Ex.: Matemática',
    placeholderDaDescricao: 'Ex.: Turma de segunda e quarta, com a professora Ana',
    eventosSubtitulo: 'Organize suas avaliações e acompanhe as próximas datas.',
    placeholderDoEvento: 'Ex.: Prova dos capítulos 1 e 2',
    assistente: 'Assistente',
    assistenteSugestoes: [
      { rotulo: 'Resumir a aula', pergunta: 'Faça um resumo da aula.' },
      { rotulo: 'Conceitos principais', pergunta: 'Liste os conceitos principais da aula, com uma explicação curta de cada um.' },
      { rotulo: 'Perguntas de revisão', pergunta: 'Crie 5 perguntas de revisão sobre a aula, com as respostas no final.' }
    ]
  },

  identidade: {
    paletaDeCores: ['#2563eb', '#7c3aed', '#db2777', '#dc2626', '#ea580c', '#16a34a', '#0891b2', '#334155'],
    iconePadrao: '📚'
  }
}
