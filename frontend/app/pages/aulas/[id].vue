<script setup lang="ts">
import { ArrowLeft } from '@lucide/vue'
import type { RouteLocationNormalized } from 'vue-router'
import type { Anotacao, AulaDaPagina, ImagemAula, ModoPainel, Tag } from '~/types/anotacao'
import type { FocoAssistente } from '~/types/assistente'

// Página de uma aula: lista de anotações à esquerda, da altura toda (recolhível), e, ao lado dela,
// a galeria de imagens avulsas no topo (painel ajustável) e o editor da anotação selecionada.
// À direita, o assistente de IA (recolhível), que responde perguntas sobre as anotações e imagens.
//
// Uma aula recorrente ainda não existe no backend e chega como /aulas/recorrente?disciplinaId=&data=&horario=.
// Ela é cadastrada quando recebe a primeira anotação ou imagem, e então a URL passa a ser /aulas/{id}.
// A chave fixa mantém a página montada nessa troca, para o editor não perder o que está sendo digitado.
definePageMeta({ key: 'pagina-da-aula' })

interface EditorExposto {
  salvarAgora: () => Promise<void>
  temPendencia: () => boolean
  prepararSaida: () => Promise<boolean>
}

const FRACAO_INICIAL = 0.4
const FRACAO_MINIMA = 0.15
const FRACAO_MAXIMA = 0.85

const route = useRoute()
const router = useRouter()
const {
  buscarAula,
  cadastrarAulaRecorrente,
  listarPorAula,
  listarImagensDaAula,
  listarTags,
  renomearTag,
  excluirTag
} = useAnotacoes()
const { listar: listarDisciplinas, listarParticipantes } = useDisciplinas()
const { usuario } = useAuth()
const { aplicacao, termos, g } = useAplicacao()
const campos = aplicacao.camposDoEncontro
const campoTitulo = campoTituloDoEncontro(campos)
// com campo obrigatório no encontro (o título da sessão), o dono preenche o formulário para criar a ocorrência
const exigeFormularioParaCriar = campos.some(campo => campo.obrigatorio)
const camposDaNovaAula = ref<ValoresDosCampos>(valoresDosCampos(campos))

const aula = ref<AulaDaPagina | null>(null)
// só vale para uma aula recorrente (ainda não criada): só o dono da disciplina cria a aula; null = ainda descobrindo
const ehDono = ref<boolean | null>(null)
const criandoAula = ref(false)
const erroCriarAula = ref('')
const carregandoAula = ref(true)
const erroAula = ref('')
const anotacoes = ref<Anotacao[]>([])
const imagens = ref<ImagemAula[]>([])
const carregandoConteudo = ref(false)
const erroConteudo = ref('')
const tagsDaDisciplina = ref<Tag[]>([]) // em ordem alfabética, como a API devolve

// null: o editor está com uma anotação nova; a chave só muda quando a pessoa troca de anotação,
// para que a anotação nova, ao ser salva, continue no mesmo editor
const selecionadaId = ref<string | null>(null)
const chaveEditor = ref(0)
const editor = ref<EditorExposto | null>(null)

const modoPainel = ref<ModoPainel>('normal')
const fracaoPainel = ref(FRACAO_INICIAL)
const listaRecolhida = ref(false)
const assistenteRecolhido = ref(true)
const focoAssistente = ref<FocoAssistente | null>(null)
const sugestaoAssistente = ref<string | null>(null)
const colunaPrincipal = ref<HTMLElement | null>(null)
let redimensionando = false

let chaveCarregada = ''
let cadastroDaAula: Promise<string> | null = null

const anotacaoSelecionada = computed(() =>
  anotacoes.value.find(anotacao => anotacao.id === selecionadaId.value) ?? null
)
const aulaIdNoBackend = computed(() => (aula.value && !aula.value.recorrente ? aula.value.id : null))
const estiloPainel = computed(() => {
  if (modoPainel.value === 'normal') return { height: `${fracaoPainel.value * 100}%` }
  if (modoPainel.value === 'maximizado') return { flex: '1 1 auto' }
  return {}
})

function texto(valor: unknown) {
  return typeof valor === 'string' ? valor : ''
}

// identifica a aula de uma rota; a aula recorrente é identificada pela disciplina, data e horário
function chaveDaRota(rota: RouteLocationNormalized) {
  const id = texto(rota.params.id)
  if (id !== 'recorrente') return id
  return ['recorrente', rota.query.disciplinaId, rota.query.data, rota.query.horario].map(texto).join('|')
}

async function carregar() {
  const chave = chaveDaRota(route)
  chaveCarregada = chave
  aula.value = null
  erroAula.value = ''
  carregandoAula.value = true
  anotacoes.value = []
  imagens.value = []
  tagsDaDisciplina.value = []
  selecionadaId.value = null
  focoAssistente.value = null
  ehDono.value = null
  erroCriarAula.value = ''

  try {
    // a lista de disciplinas traz o nome personalizado; sem ela, fica o nome do backend
    const disciplinas = listarDisciplinas().catch(() => [])

    if (texto(route.params.id) === 'recorrente') {
      const disciplinaId = texto(route.query.disciplinaId)
      const data = texto(route.query.data)
      const horario = texto(route.query.horario)
      if (!disciplinaId || !data || !horario) {
        erroAula.value = `O endereço ${g.encontro.desta} ${termos.encontro} está incompleto.`
        return
      }
      const disciplina = (await disciplinas).find(item => item.id === disciplinaId)
      if (!disciplina) {
        erroAula.value = `Não foi possível encontrar ${g.grupo.a} ${termos.grupo} ${g.encontro.desta} ${termos.encontro}.`
        return
      }
      aula.value = {
        id: `recorrente-${disciplinaId}-${data}`,
        data,
        horario,
        ...(campoTitulo ? { [campoTitulo.chave]: texto(route.query[campoTitulo.chave]) || null } : {}),
        recorrente: true,
        disciplinaId,
        disciplinaNome: disciplina.nome
      }
    }
    else {
      const [encontrada, lista] = await Promise.all([buscarAula(texto(route.params.id)), disciplinas])
      const disciplina = lista.find(item => item.id === encontrada.disciplinaId)
      aula.value = { ...encontrada, disciplinaNome: disciplina?.nome ?? encontrada.disciplinaNome }
    }
  }
  catch (erro) {
    console.error('[aula] erro ao carregar a aula:', erro)
    erroAula.value = mensagemDeErro(erro, `Não foi possível carregar ${g.encontro.a} ${termos.encontro}.`)
    return
  }
  finally {
    if (chave === chaveCarregada) carregandoAula.value = false
  }

  if (chave === chaveCarregada) {
    if (aula.value?.recorrente) void descobrirDono(chave, aula.value.disciplinaId)
    void carregarTags()
    await carregarConteudo(chave)
  }
}

// Uma aula que ainda não existe só é criada pelo dono da disciplina; os outros esperam por ele.
async function descobrirDono(chave: string, disciplinaId: string) {
  let dono = false
  try {
    const participantes = await listarParticipantes(disciplinaId)
    dono = participantes.some(p => p.papel === 'DONO' && p.usuarioId === usuario.value?.id)
  }
  catch (erro) {
    console.error('[aula] erro ao descobrir o dono do grupo:', erro)
  }
  if (chave === chaveCarregada) ehDono.value = dono
}

// o dono cria a aula antes de qualquer anotação; depois disso a página passa a ser /aulas/{id}
async function criarAula() {
  criandoAula.value = true
  erroCriarAula.value = ''
  try {
    await obterAulaId()
  }
  catch (erro) {
    console.error('[aula] erro ao criar a aula:', erro)
    erroCriarAula.value = mensagemDeErro(erro, `Não foi possível criar ${g.encontro.a} ${termos.encontro}.`)
  }
  finally {
    criandoAula.value = false
  }
}

async function carregarConteudo(chave: string) {
  erroConteudo.value = ''
  if (aula.value && !aula.value.recorrente) {
    carregandoConteudo.value = true
    try {
      const [anotacoesDaAula, imagensDaAula] = await Promise.all([
        listarPorAula(aula.value.id),
        listarImagensDaAula(aula.value.id)
      ])
      if (chave !== chaveCarregada) return
      anotacoes.value = anotacoesDaAula
      imagens.value = imagensDaAula
    }
    catch (erro) {
      console.error('[aula] erro ao carregar o conteúdo da aula:', erro)
      erroConteudo.value = mensagemDeErro(erro, `Não foi possível carregar as anotações e imagens ${g.encontro.desta} ${termos.encontro}.`)
    }
    finally {
      carregandoConteudo.value = false
    }
  }

  // abre a anotação pedida na URL (ex: vinda da pesquisa) ou a primeira; sem anotações, o editor
  // já começa uma nova
  const perguntaPedida = texto(route.query.pergunta)
  if (perguntaPedida && aula.value && !aula.value.recorrente) sugerirPergunta(perguntaPedida)
  const pedida = texto(route.query.anotacao)
  selecionadaId.value = anotacoes.value.find(anotacao => anotacao.id === pedida)?.id ?? anotacoes.value[0]?.id ?? null
  chaveEditor.value++
}

// as tags são da disciplina; uma aula recorrente já sabe a disciplina, então também tem a lista
async function carregarTags() {
  if (!aula.value) return
  try {
    tagsDaDisciplina.value = await listarTags(aula.value.disciplinaId)
  }
  catch (erro) {
    // sem a lista, ainda dá para digitar tags novas
    console.error('[aula] erro ao carregar tags:', erro)
  }
}

function ordenarTags(tags: Tag[]) {
  return [...tags].sort((tagA, tagB) => tagA.nome.localeCompare(tagB.nome, 'pt-BR', { sensitivity: 'base' }))
}

// o nome muda em todas as anotações da disciplina; as da página são atualizadas sem recarregar
async function renomearTagDaDisciplina(tag: Tag, nome: string) {
  const renomeada = await renomearTag(tag.id, nome)
  tagsDaDisciplina.value = ordenarTags(tagsDaDisciplina.value.map(item => (item.id === tag.id ? renomeada : item)))
  anotacoes.value = anotacoes.value.map(anotacao => ({
    ...anotacao,
    tags: anotacao.tags.map(nomeAtual => (nomeAtual === tag.nome ? renomeada.nome : nomeAtual))
  }))
}

async function excluirTagDaDisciplina(tag: Tag) {
  await excluirTag(tag.id)
  tagsDaDisciplina.value = tagsDaDisciplina.value.filter(item => item.id !== tag.id)
  anotacoes.value = anotacoes.value.map(anotacao => ({
    ...anotacao,
    tags: anotacao.tags.filter(nomeAtual => nomeAtual !== tag.nome)
  }))
}

// garante que a aula exista no backend; anotações e fotos enviadas juntas esperam o mesmo cadastro
function obterAulaId(): Promise<string> {
  const atual = aula.value
  if (!atual) return Promise.reject(new Error(`${g.encontro.A} ${termos.encontro} ainda não foi carregad${g.encontro.fim}.`))
  if (!atual.recorrente) return Promise.resolve(atual.id)
  if (exigeFormularioParaCriar && faltaCampoObrigatorio(campos, camposDaNovaAula.value)) {
    return Promise.reject(new Error(`Informe ${frasePedindoCampos(campos)} ${g.encontro.da} ${termos.encontro} e use "Criar ${g.encontro.esta} ${termos.encontro}" antes de anotar.`))
  }

  cadastroDaAula ??= (async () => {
    const cadastrada = await cadastrarAulaRecorrente(atual, exigeFormularioParaCriar ? camposDaNovaAula.value : undefined)
    aula.value = { ...atual, ...cadastrada, recorrente: false, disciplinaNome: atual.disciplinaNome }
    chaveCarregada = cadastrada.id // a troca de URL a seguir não recarrega a página
    await router.replace(`/aulas/${cadastrada.id}`)
    return cadastrada.id
  })().finally(() => {
    cadastroDaAula = null
  })
  return cadastroDaAula
}

async function selecionar(anotacaoId: string | null) {
  if (anotacaoId !== null && anotacaoId === selecionadaId.value) return
  if (editor.value && !(await editor.value.prepararSaida())) return
  selecionadaId.value = anotacaoId
  chaveEditor.value++
}

function aoSalvarAnotacao(anotacao: Anotacao) {
  // uma tag que a página ainda não conhecia acabou de ser criada na disciplina
  if (anotacao.tags.some(nome => !tagsDaDisciplina.value.some(tag => tag.nome.toLowerCase() === nome.toLowerCase()))) {
    void carregarTags()
  }

  const indice = anotacoes.value.findIndex(item => item.id === anotacao.id)
  if (indice >= 0) {
    anotacoes.value = anotacoes.value.map(item => (item.id === anotacao.id ? anotacao : item))
    return
  }
  // a anotação nova acabou de ser criada: entra no fim da lista e continua no editor
  anotacoes.value = [...anotacoes.value, anotacao]
  if (selecionadaId.value === null) selecionadaId.value = anotacao.id
}

function aoExcluirAnotacao(anotacaoId: string) {
  const indice = anotacoes.value.findIndex(item => item.id === anotacaoId)
  anotacoes.value = anotacoes.value.filter(item => item.id !== anotacaoId)
  const vizinha = anotacoes.value[Math.min(indice, anotacoes.value.length - 1)]
  selecionadaId.value = vizinha?.id ?? null
  chaveEditor.value++
}

// uma recomendação pede uma pergunta: o assistente abre com ela escrita, e quem envia é a pessoa
function sugerirPergunta(pergunta: string | null) {
  if (!pergunta) return
  sugestaoAssistente.value = pergunta
  assistenteRecolhido.value = false
}

// "Perguntar ao assistente" numa imagem ou anotação abre o assistente com ela em foco
function perguntarSobre(foco: FocoAssistente) {
  focoAssistente.value = foco
  assistenteRecolhido.value = false
}

// a numeração é a mesma do material que o assistente recebe: a ordem da galeria
function perguntarSobreImagem(imagem: ImagemAula) {
  const numero = imagens.value.findIndex(item => item.id === imagem.id) + 1
  perguntarSobre({
    tipo: 'IMAGEM',
    id: imagem.id,
    rotulo: imagem.legenda ? `imagem ${numero} (${imagem.legenda})` : `imagem ${numero}`
  })
}

function perguntarSobreAnotacao(anotacaoId: string) {
  const anotacao = anotacoes.value.find(item => item.id === anotacaoId)
  if (!anotacao) return
  const trecho = (anotacao.conteudo ?? '').trim().replace(/\s+/g, ' ')
  const nome = anotacao.titulo ?? (trecho.length > 40 ? `${trecho.slice(0, 40)}…` : trecho)
  perguntarSobre({ tipo: 'ANOTACAO', id: anotacao.id, rotulo: `anotação "${nome}"` })
}

function voltar() {
  // sem histórico (link aberto direto), volta para a agenda
  if (window.history.state?.back) router.back()
  else navigateTo('/agenda')
}

function definirFracao(fracao: number) {
  fracaoPainel.value = Math.min(FRACAO_MAXIMA, Math.max(FRACAO_MINIMA, fracao))
}

function iniciarRedimensionamento(evento: PointerEvent) {
  redimensionando = true
  ;(evento.currentTarget as HTMLElement).setPointerCapture(evento.pointerId)
}

function redimensionar(evento: PointerEvent) {
  if (!redimensionando || !colunaPrincipal.value) return
  const caixa = colunaPrincipal.value.getBoundingClientRect()
  definirFracao((evento.clientY - caixa.top) / caixa.height)
}

function terminarRedimensionamento() {
  redimensionando = false
}

function ajustarComTeclado(evento: KeyboardEvent) {
  const passo = 0.05
  if (evento.key === 'ArrowUp') definirFracao(fracaoPainel.value - passo)
  else if (evento.key === 'ArrowDown') definirFracao(fracaoPainel.value + passo)
  else if (evento.key === 'Home') definirFracao(FRACAO_MINIMA)
  else if (evento.key === 'End') definirFracao(FRACAO_MAXIMA)
  else return
  evento.preventDefault()
}

// fechar ou recarregar a aba com texto ainda não salvo pede confirmação ao navegador
function avisarAoFecharAba(evento: BeforeUnloadEvent) {
  if (editor.value?.temPendencia()) {
    evento.preventDefault()
    evento.returnValue = ''
  }
}

watch(() => route.fullPath, () => {
  if (chaveDaRota(route) !== chaveCarregada) void carregar()
})

// antes de ir para outra aula ou sair da página, o editor salva o que estiver pendente
onBeforeRouteUpdate(async (destino) => {
  if (chaveDaRota(destino) === chaveCarregada) return true
  return editor.value ? await editor.value.prepararSaida() : true
})

onBeforeRouteLeave(async () => (editor.value ? await editor.value.prepararSaida() : true))

onMounted(() => {
  window.addEventListener('beforeunload', avisarAoFecharAba)
  void carregar()
})

onBeforeUnmount(() => {
  window.removeEventListener('beforeunload', avisarAoFecharAba)
})

useHead(() => ({ title: aula.value ? `${aula.value.disciplinaNome} · ${formatarDataDaAula(aula.value.data)}` : termos.Encontro }))
</script>

<template>
  <div class="pagina-aula">
    <header class="cabecalho-aula">
      <button type="button" class="voltar" aria-label="Voltar" title="Voltar" @click="voltar">
        <ArrowLeft :size="18" :stroke-width="1.8" aria-hidden="true" />
      </button>
      <div class="identificacao">
        <h1>{{ aula?.disciplinaNome ?? (carregandoAula ? `Carregando ${termos.encontro}...` : termos.Encontro) }}</h1>
        <p v-if="aula && campoTitulo && aula[campoTitulo.chave]" class="topico-aula">{{ aula[campoTitulo.chave] }}</p>
        <p v-if="aula">
          {{ formatarDataDaAula(aula.data) }} · {{ aula.horario }}<template v-if="detalhesDoEncontro(campos, aula).length"> · {{ detalhesDoEncontro(campos, aula).join(' · ') }}</template>
          <span v-if="aula.recorrente" class="selo">{{ termos.Encontro }} recorrente</span>
        </p>
      </div>
    </header>

    <p v-if="erroAula" class="mensagem-erro erro-pagina" role="alert">{{ erroAula }}</p>

    <p v-else-if="aula?.recorrente && ehDono === null" class="aviso-aula" role="status">Carregando {{ termos.encontro }}...</p>

    <p v-else-if="aula?.recorrente && !ehDono" class="aviso-aula" role="status">
      {{ g.encontro.Esta }} {{ termos.encontro }} ainda não foi abert{{ g.encontro.fim }} pelo {{ termos.dono }} {{ g.grupo.da }} {{ termos.grupo }}. Quando ele criar {{ g.encontro.a }} {{ termos.encontro }}, você poderá anotar {{ g.encontro.nela }} e enviar imagens.
    </p>

    <template v-else-if="aula">
    <details v-if="!aula.recorrente" class="recomendacoes-aula">
      <summary>Recomendações</summary>
      <RecomendacoesCard
        :disciplina-id="aula.disciplinaId"
        :aula-id="aula.id"
        @perguntar="sugerirPergunta($event.pergunta)"
      />
    </details>

    <div v-if="aula.recorrente" class="aviso-aula">
      <span>{{ g.encontro.Esta }} {{ termos.encontro }} está na agenda, mas ainda não foi criad{{ g.encontro.fim }}.</span>
      <template v-if="exigeFormularioParaCriar">
        <template v-for="campo in campos" :key="campo.chave">
          <select v-if="campo.tipo === 'selecao'" v-model="camposDaNovaAula[campo.chave]" :aria-label="campo.rotulo" :disabled="criandoAula">
            <option value="" disabled>{{ campo.rotulo }}</option>
            <option v-for="opcao in campo.opcoes" :key="opcao.valor" :value="opcao.valor">{{ opcao.rotulo }}</option>
          </select>
          <input
            v-else
            v-model="camposDaNovaAula[campo.chave]"
            type="text"
            :maxlength="campo.maximo"
            :aria-label="campo.rotulo"
            :placeholder="campo.placeholder ?? campo.rotulo"
            :disabled="criandoAula"
          >
        </template>
      </template>
      <button type="button" class="botao-criar-aula" :disabled="criandoAula" @click="criarAula">
        {{ criandoAula ? 'Criando...' : `Criar ${g.encontro.esta} ${termos.encontro}` }}
      </button>
      <span v-if="erroCriarAula" class="mensagem-erro" role="alert">{{ erroCriarAula }}</span>
    </div>

    <div
      class="area-aula"
      :class="{
        'com-lista-recolhida': listaRecolhida,
        'com-assistente-recolhido': assistenteRecolhido,
        'galeria-maximizada': modoPainel === 'maximizado'
      }"
    >
      <!-- com a galeria maximizada, ela ocupa todo o espaço abaixo do cabeçalho -->
      <ListaAnotacoes
        v-show="modoPainel !== 'maximizado'"
        :anotacoes="anotacoes"
        :selecionada-id="selecionadaId"
        :carregando="carregandoConteudo"
        :recolhida="listaRecolhida"
        @selecionar="selecionar"
        @nova="selecionar(null)"
        @alternar="listaRecolhida = !listaRecolhida"
      />

      <div ref="colunaPrincipal" class="coluna-principal">
        <div class="painel-imagens" :class="`painel-${modoPainel}`" :style="estiloPainel">
          <PainelGaleria
            v-model:imagens="imagens"
            v-model:modo="modoPainel"
            :aula-id="aulaIdNoBackend"
            :obter-aula-id="obterAulaId"
            :carregando="carregandoConteudo"
            @perguntar="perguntarSobreImagem"
          />
        </div>

        <div
          v-if="modoPainel === 'normal'"
          class="alca"
          role="separator"
          tabindex="0"
          aria-orientation="horizontal"
          aria-label="Ajustar altura da galeria"
          :aria-valuenow="Math.round(fracaoPainel * 100)"
          :aria-valuemin="Math.round(FRACAO_MINIMA * 100)"
          :aria-valuemax="Math.round(FRACAO_MAXIMA * 100)"
          title="Arraste para ajustar a altura da galeria (duplo clique volta ao tamanho inicial)"
          @pointerdown="iniciarRedimensionamento"
          @pointermove="redimensionar"
          @pointerup="terminarRedimensionamento"
          @pointercancel="terminarRedimensionamento"
          @dblclick="fracaoPainel = FRACAO_INICIAL"
          @keydown="ajustarComTeclado"
        >
          <span class="pegador" aria-hidden="true" />
        </div>

        <div v-show="modoPainel !== 'maximizado'" class="area-editor">
          <p v-if="erroConteudo" class="mensagem-erro erro-conteudo" role="alert">{{ erroConteudo }}</p>
          <EditorAnotacao
            v-else-if="!carregandoConteudo"
            :key="chaveEditor"
            ref="editor"
            :anotacao="anotacaoSelecionada"
            :tags-da-disciplina="tagsDaDisciplina"
            :renomear-tag="renomearTagDaDisciplina"
            :excluir-tag="excluirTagDaDisciplina"
            :obter-aula-id="obterAulaId"
            @salva="aoSalvarAnotacao"
            @excluida="aoExcluirAnotacao"
            @perguntar="perguntarSobreAnotacao"
          />
        </div>
      </div>

      <PainelAssistente
        v-show="modoPainel !== 'maximizado'"
        v-model:foco="focoAssistente"
        v-model:sugestao="sugestaoAssistente"
        :aula-id="aulaIdNoBackend"
        :recolhida="assistenteRecolhido"
        @alternar="assistenteRecolhido = !assistenteRecolhido"
      />
    </div>
    </template>
  </div>
</template>

<style scoped>
.recomendacoes-aula {
  padding: 8px 20px;
  border-bottom: 1px solid #e2e8f0;
  background: #fff;
}

.recomendacoes-aula summary {
  color: #1e3a8a;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}

.recomendacoes-aula[open] summary {
  margin-bottom: 8px;
}

.aviso-aula {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  margin: 0;
  padding: 12px 20px;
  border-bottom: 1px solid #e2e8f0;
  background: #eff6ff;
  color: #1e3a8a;
  font-size: 14px;
}

.botao-criar-aula {
  padding: 6px 14px;
  border: 1px solid #2563eb;
  border-radius: 6px;
  background: #2563eb;
  color: #fff;
  font: inherit;
  font-weight: 600;
  cursor: pointer;
}

.botao-criar-aula:disabled {
  opacity: 0.6;
  cursor: default;
}

.pagina-aula {
  display: flex;
  flex-direction: column;
  width: 100%;
  height: 100vh;
  min-height: 0;
  overflow: hidden;
  background: #f7f8fa;
}

.cabecalho-aula {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 20px;
  border-bottom: 1px solid #e2e8f0;
  background: #fff;
}

.voltar {
  display: grid;
  flex: 0 0 36px;
  width: 36px;
  height: 36px;
  place-items: center;
  padding: 0;
  border: 1px solid #dfe3e8;
  border-radius: 8px;
  background: #fff;
  color: #334155;
  cursor: pointer;
}

.voltar:hover {
  background: #f1f5f9;
}

.identificacao {
  min-width: 0;
}

h1 {
  overflow: hidden;
  margin: 0;
  color: #0f172a;
  font-size: 20px;
  font-weight: 700;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.identificacao p {
  margin: 2px 0 0;
  color: #64748b;
  font-size: 13px;
}

.identificacao .topico-aula {
  overflow: hidden;
  margin: 2px 0 0;
  color: #334155;
  font-size: 15px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.selo {
  margin-left: 6px;
  padding: 1px 8px;
  border-radius: 999px;
  background: #f1f5f9;
  color: #475569;
  font-size: 11px;
  font-weight: 600;
}

.area-aula {
  --largura-lista: 300px;
  --largura-assistente: 360px;
  display: grid;
  flex: 1;
  grid-template-columns: var(--largura-lista) minmax(0, 1fr) var(--largura-assistente);
  min-height: 0;
}

.area-aula.com-lista-recolhida {
  --largura-lista: 52px;
}

.area-aula.com-assistente-recolhido {
  --largura-assistente: 52px;
}

.area-aula.galeria-maximizada {
  grid-template-columns: minmax(0, 1fr);
}

.coluna-principal {
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
}

.painel-imagens {
  flex: 0 0 auto;
  min-height: 0;
  overflow: hidden;
}

.painel-recolhido {
  border-bottom: 1px solid #e2e8f0;
}

.alca {
  position: relative;
  flex: 0 0 10px;
  display: grid;
  place-items: center;
  border-top: 1px solid #e2e8f0;
  border-bottom: 1px solid #e2e8f0;
  background: #f1f5f9;
  cursor: row-resize;
  touch-action: none;
}

.alca:hover,
.alca:focus-visible {
  background: #dbeafe;
  outline: none;
}

.pegador {
  width: 40px;
  height: 4px;
  border-radius: 999px;
  background: #94a3b8;
}

.area-editor {
  flex: 1;
  min-width: 0;
  min-height: 0;
  background: #fff;
}

.mensagem-erro {
  margin: 0;
  color: #b91c1c;
  font-size: 14px;
}

.erro-pagina,
.erro-conteudo {
  padding: 20px 24px;
}

.voltar:focus-visible {
  outline: 2px solid rgb(37 99 235 / 55%);
  outline-offset: 2px;
}

/* em telas estreitas, a lista fica acima da galeria e do editor, e o assistente vira uma gaveta */
@media (max-width: 900px) {
  .area-aula,
  .area-aula.com-lista-recolhida {
    grid-template-columns: minmax(0, 1fr);
    grid-template-rows: minmax(0, 30%) minmax(0, 1fr);
  }

  .area-aula.com-lista-recolhida {
    grid-template-rows: auto minmax(0, 1fr);
  }

  .area-aula.galeria-maximizada {
    grid-template-rows: minmax(0, 1fr);
  }
}
</style>
