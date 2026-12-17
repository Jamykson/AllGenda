import { isAxiosError } from 'axios'
import type { RouteLocationRaw } from 'vue-router'
import type { Anotacao, AulaDaAnotacao, AulaDaPagina, ImagemAnotacao, ImagemAula, Tag, VisibilidadeAnotacao } from '~/types/anotacao'

// Limites aceitos pelo backend (app.uploads.* no application.properties).
export const TIPOS_DE_IMAGEM = ['image/png', 'image/jpeg', 'image/webp']
export const TAMANHO_MAXIMO_IMAGEM = 5 * 1024 * 1024
export const MAXIMO_IMAGENS_POR_ANOTACAO = 10
export const TAMANHO_MAXIMO_TITULO = 150
export const TAMANHO_MAXIMO_LEGENDA = 300

// Um arquivo de 5 MB pode demorar mais que o timeout padrão do $api (5 s) numa rede lenta.
const TIMEOUT_UPLOAD = 30_000

/**
 * Texto para mostrar ao usuário a partir de um erro da API.
 * Usa o "detail" do Problem Detail quando o backend o envia; senão, a mensagem padrão.
 */
export function mensagemDeErro(erro: unknown, padrao: string): string {
  if (isAxiosError(erro)) {
    const detalhe = (erro.response?.data as { detail?: unknown } | undefined)?.detail
    if (typeof detalhe === 'string' && detalhe.trim()) {
      return detalhe
    }
    if (erro.response?.status === 413) {
      return 'A imagem passa de 5 MB.'
    }
  }
  return padrao
}

/** Status HTTP de um erro da API, ou undefined quando a falha não teve resposta (ex: rede). */
export function statusDoErro(erro: unknown): number | undefined {
  return isAxiosError(erro) ? erro.response?.status : undefined
}

/**
 * Endereço da página de uma aula. Uma aula recorrente ainda não existe no backend, então a página
 * recebe pela URL o que precisa para mostrá-la e para cadastrá-la quando ela ganhar conteúdo.
 */
export function rotaDaAula(aula: Pick<AulaDaAnotacao, 'id' | 'data' | 'horario' | 'recorrente' | 'disciplinaId'>): RouteLocationRaw {
  if (!aula.recorrente) {
    return `/aulas/${aula.id}`
  }
  // o campo que dá nome ao encontro (o tópico da aula) já pode vir preenchido; só ele vai pela URL
  const { aplicacao } = useAplicacao()
  const campoTitulo = campoTituloDoEncontro(aplicacao.camposDoEncontro)
  const titulo = campoTitulo ? (aula as Record<string, unknown>)[campoTitulo.chave] : null
  return {
    path: '/aulas/recorrente',
    query: {
      disciplinaId: aula.disciplinaId,
      data: aula.data,
      horario: aula.horario,
      ...(campoTitulo && typeof titulo === 'string' && titulo ? { [campoTitulo.chave]: titulo } : {})
    }
  }
}

/**
 * Chamadas à API de anotações, tags e imagens (anexadas a anotações ou avulsas na aula).
 *
 * Uso:
 *   const { listarPorAula, criar } = useAnotacoes()
 */
export function useAnotacoes() {
  const { $api } = useNuxtApp()
  const { aplicacao, termos, g } = useAplicacao()

  async function listarPorAula(aulaId: string) {
    const { data } = await $api.get<Anotacao[]>('/api/anotacoes', { params: { encontroId: aulaId } })
    return data
  }

  async function listarPorDisciplina(disciplinaId: string) {
    const { data } = await $api.get<Anotacao[]>('/api/anotacoes', { params: { grupoId: disciplinaId } })
    return data
  }

  // as anotações da disciplina escritas por outras pessoas; 403 sem participação aceita
  async function listarDosColegas(disciplinaId: string) {
    const { data } = await $api.get<Anotacao[]>(`/api/grupos/${disciplinaId}/anotacoes/colegas`)
    return data
  }

  // com a disciplina, as tags dela; sem, as de todas as disciplinas do usuário (em ordem alfabética)
  async function listarTags(disciplinaId?: string) {
    const { data } = await $api.get<Tag[]>('/api/tags', { params: disciplinaId ? { grupoId: disciplinaId } : {} })
    return data
  }

  // vale para todas as anotações da disciplina; qualquer participante renomeia ou exclui
  async function renomearTag(tagId: string, nome: string) {
    const { data } = await $api.patch<Tag>(`/api/tags/${tagId}`, { nome })
    return data
  }

  async function excluirTag(tagId: string) {
    await $api.delete(`/api/tags/${tagId}`)
  }

  // título e conteúdo vazios vão como null; a API exige ao menos um dos dois
  async function criar(
    aulaId: string,
    titulo: string,
    conteudo: string,
    tags: string[],
    visibilidade: VisibilidadeAnotacao = 'GRUPO'
  ) {
    const { data } = await $api.post<Anotacao>('/api/anotacoes', {
      encontroId: aulaId,
      titulo: titulo || null,
      conteudo: conteudo || null,
      tags,
      visibilidade
    })
    return data
  }

  // só o autor edita; a API substitui os dois campos, então o título é sempre reenviado
  async function editar(anotacaoId: string, titulo: string, conteudo: string) {
    const { data } = await $api.patch<Anotacao>(`/api/anotacoes/${anotacaoId}`, {
      titulo: titulo || null,
      conteudo: conteudo || null
    })
    return data
  }

  // só o autor alterna; uma anotação privada só ele vê, e o assistente não a lê
  async function alterarVisibilidade(anotacaoId: string, visibilidade: VisibilidadeAnotacao) {
    const { data } = await $api.patch<Anotacao>(`/api/anotacoes/${anotacaoId}/visibilidade`, { visibilidade })
    return data
  }

  // a API só acrescenta tags; não há como remover uma tag de uma anotação
  async function acrescentarTags(anotacaoId: string, tags: string[]) {
    const { data } = await $api.post<Anotacao>(`/api/anotacoes/${anotacaoId}/tags`, tags)
    return data
  }

  // qualquer participante remove; o nome vai na query porque uma tag pode ter "/"
  async function removerTag(anotacaoId: string, nome: string) {
    const { data } = await $api.delete<Anotacao>(`/api/anotacoes/${anotacaoId}/tags`, { params: { nome } })
    return data
  }

  async function excluir(anotacaoId: string) {
    await $api.delete(`/api/anotacoes/${anotacaoId}`)
  }

  async function anexarImagem(anotacaoId: string, arquivo: File) {
    const formulario = new FormData()
    formulario.append('arquivo', arquivo)
    const { data } = await $api.post<ImagemAnotacao>(
      `/api/anotacoes/${anotacaoId}/imagens`,
      formulario,
      { timeout: TIMEOUT_UPLOAD }
    )
    return data
  }

  async function removerImagem(imagem: ImagemAnotacao) {
    await $api.delete(imagem.url)
  }

  async function listarImagensDaAula(aulaId: string) {
    const { data } = await $api.get<ImagemAula[]>(`/api/encontros/${aulaId}/imagens`)
    return data
  }

  async function adicionarImagemAula(aulaId: string, arquivo: File, legenda: string) {
    const formulario = new FormData()
    formulario.append('arquivo', arquivo)
    if (legenda) {
      formulario.append('legenda', legenda)
    }
    const { data } = await $api.post<ImagemAula>(
      `/api/encontros/${aulaId}/imagens`,
      formulario,
      { timeout: TIMEOUT_UPLOAD }
    )
    return data
  }

  // ids: todas as imagens da aula, na nova ordem; qualquer participante reordena
  async function reordenarImagensDaAula(aulaId: string, ids: string[]) {
    const { data } = await $api.put<ImagemAula[]>(`/api/encontros/${aulaId}/imagens/ordem`, ids)
    return data
  }

  // só o autor edita; legenda vazia deixa a imagem sem legenda
  async function editarLegenda(imagem: ImagemAula, legenda: string) {
    const { data } = await $api.patch<ImagemAula>(imagem.url, { legenda: legenda || null })
    return data
  }

  async function removerImagemAula(imagem: ImagemAula) {
    await $api.delete(imagem.url)
  }

  // <img src> não envia o token, então a imagem é baixada aqui e exibida com URL.createObjectURL.
  // Serve tanto para imagens de anotação quanto para imagens avulsas da aula.
  async function baixarImagem(imagem: { url: string }) {
    const { data } = await $api.get<Blob>(imagem.url, { responseType: 'blob' })
    return data
  }

  async function buscarAula(aulaId: string) {
    const { data } = await $api.get<AulaDaPagina>(`/api/aulas/${aulaId}`)
    return data
  }

  // Cadastra no backend uma aula recorrente (gerada no navegador), com a mesma data e o mesmo horário.
  // As telas escondem a aula recorrente quando existe uma aula real igual, então ela passa a ser uma aula normal.
  // `campos` são os valores do formulário de criação (aplicações com campos obrigatórios); sem eles, valem os
  // que a aula já traz (o tópico, vindo pela URL).
  async function cadastrarAulaRecorrente(aula: AulaDaAnotacao, campos?: Record<string, string>) {
    if (!aula.disciplinaId) {
      throw new Error(`${g.encontro.A} ${termos.encontro} recorrente não informa ${g.grupo.a} ${termos.grupo}.`)
    }
    const { data } = await $api.post<AulaDaPagina>('/api/aulas', {
      disciplinaId: aula.disciplinaId,
      data: aula.data,
      horario: aula.horario,
      // os campos opcionais vazios vão como null
      ...Object.fromEntries(aplicacao.camposDoEncontro.map(campo =>
        [campo.chave, valorParaApi(campo, campos?.[campo.chave] ?? String(aula[campo.chave] ?? ''))]))
    })
    return data
  }

  return {
    listarPorAula,
    listarPorDisciplina,
    listarDosColegas,
    listarTags,
    renomearTag,
    excluirTag,
    criar,
    editar,
    alterarVisibilidade,
    acrescentarTags,
    removerTag,
    excluir,
    anexarImagem,
    removerImagem,
    listarImagensDaAula,
    adicionarImagemAula,
    reordenarImagensDaAula,
    editarLegenda,
    removerImagemAula,
    baixarImagem,
    buscarAula,
    cadastrarAulaRecorrente
  }
}
