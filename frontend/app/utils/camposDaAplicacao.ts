import type { CampoDaAplicacao } from '~/config/aplicacao'

// Ferramentas para montar formulários, validações e listas a partir da descrição dos campos de uma
// aplicação (config/aplicacoes/*.ts). Valores de formulário são sempre texto: o número é convertido só ao enviar.

export type ValoresDosCampos = Record<string, string>

/** os valores de formulário a partir de um objeto da API (campos ausentes ficam vazios) */
export function valoresDosCampos(campos: CampoDaAplicacao[], origem?: Record<string, unknown> | null): ValoresDosCampos {
  return Object.fromEntries(campos.map((campo) => {
    const valor = origem?.[campo.chave]
    return [campo.chave, valor === null || valor === undefined ? '' : String(valor)]
  }))
}

/** a frase "o código, o professor e o semestre" com os campos obrigatórios */
export function frasePedindoCampos(campos: CampoDaAplicacao[]): string {
  const itens = campos.filter(campo => campo.obrigatorio).map(campo => `${campo.artigo} ${campo.nome}`)
  if (itens.length <= 1) return itens.join('')
  return `${itens.slice(0, -1).join(', ')} e ${itens.at(-1)}`
}

/** algum campo obrigatório está em branco? */
export function faltaCampoObrigatorio(campos: CampoDaAplicacao[], valores: ValoresDosCampos): boolean {
  return campos.some(campo => campo.obrigatorio && !(valores[campo.chave] ?? '').trim())
}

/** "" se o campo numérico está certo (ou vazio e opcional); senão a mensagem do campo */
// (aceita também um número: o v-model de um <input type="number"> entrega number, não texto)
export function erroDoCampoNumerico(campo: CampoDaAplicacao, texto: string | number): string {
  const limpo = String(texto ?? '').trim()
  if (limpo === '') return ''
  const numero = Number(limpo)
  const fora = (campo.minimo !== undefined && numero < campo.minimo) || (campo.limite !== undefined && numero > campo.limite)
  if (!Number.isInteger(numero) || fora) {
    return campo.erroNumero ?? `${campo.rotulo}: informe um número inteiro.`
  }
  return ''
}

/** o valor para o corpo da requisição: texto aparado, número ou null quando vazio */
export function valorParaApi(campo: CampoDaAplicacao, texto: string | number): string | number | null {
  const limpo = String(texto ?? '').trim()
  if (campo.tipo === 'numero') return limpo === '' ? null : Number(limpo)
  return limpo === '' ? null : limpo
}

/** o texto de um valor nas telas: o rótulo da opção (PROVA -> "Prova") ou o próprio valor */
export function rotuloDoValor(campo: CampoDaAplicacao, valor: unknown): string {
  if (valor === null || valor === undefined || valor === '') return ''
  if (campo.tipo === 'selecao') {
    return campo.opcoes?.find(opcao => opcao.valor === valor)?.rotulo ?? String(valor)
  }
  return campo.sufixo ? `${valor}${campo.sufixo}` : String(valor)
}

/** o campo que dá nome ao encontro nas listas (o "tópico" da aula, o "título" da sessão) */
export function campoTituloDoEncontro(campos: CampoDaAplicacao[]): CampoDaAplicacao | undefined {
  return campos.find(campo => campo.titulo)
}

/** o título do encontro; quando está vazio, o nome genérico ("Aula") */
export function tituloDoEncontro(campos: CampoDaAplicacao[], encontro: Record<string, unknown>, padrao: string): string {
  const campo = campoTituloDoEncontro(campos)
  const valor = campo ? encontro[campo.chave] : null
  return typeof valor === 'string' && valor.trim() ? valor : padrao
}

/** os outros campos do encontro com valor, em texto ("Sala 3", "Barovia · Online") */
export function detalhesDoEncontro(campos: CampoDaAplicacao[], encontro: Record<string, unknown>): string[] {
  return campos
    .filter(campo => !campo.titulo)
    .map(campo => rotuloDoValor(campo, encontro[campo.chave]))
    .filter(texto => texto !== '')
}

/** o valor de um campo numa edição (PATCH): texto aparado ("" limpa o campo); seleção vazia fica de fora */
export function valorParaEdicao(campo: CampoDaAplicacao, texto: string): string | undefined {
  const limpo = (texto ?? '').trim()
  if (campo.tipo === 'selecao' && limpo === '') return undefined
  return limpo
}

// Eventos: o campo "tipo" (Prova/Entrega, One-shot/Luta com boss...) existe em toda aplicação; os demais campos
// (peso, duração estimada) são os extras.

/** o rótulo do tipo do evento: "PROVA" -> "Prova" */
export function rotuloDoTipoDoEvento(campos: CampoDaAplicacao[], evento: Record<string, unknown>): string {
  const campo = campos.find(item => item.chave === 'tipo')
  return campo ? rotuloDoValor(campo, evento.tipo) : ''
}

/** os campos extras do evento com valor, em texto: ["30%"], ["6h"] */
export function extrasDoEvento(campos: CampoDaAplicacao[], evento: Record<string, unknown>): string[] {
  return campos
    .filter(campo => campo.chave !== 'tipo')
    .map(campo => rotuloDoValor(campo, evento[campo.chave]))
    .filter(texto => texto !== '')
}
