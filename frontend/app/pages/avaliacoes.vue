<script setup lang="ts">
import type { Avaliacao } from '~/types/avaliacao'
import type { Disciplina } from '~/types/disciplina'
import { mensagemDeErro } from '~/composables/useAnotacoes'

// A página dos eventos do grupo: as provas e entregas do AllGenda, as sessões especiais do RPGenda. O tipo e
// os campos extras do evento vêm do config da aplicação.
const { aplicacao, termos, g } = useAplicacao()
const campos = aplicacao.camposDoEvento
const campoTipo = campos.find(campo => campo.chave === 'tipo')
const camposExtras = campos.filter(campo => campo.chave !== 'tipo')
const api = useAvaliacoes()
const disciplinasApi = useDisciplinas()
const disciplinas = ref<Disciplina[]>([])
const disciplinaId = ref('')
// só o dono do grupo selecionado cadastra eventos; null enquanto descobre
const ehDono = ref<boolean | null>(null)
const { usuario } = useAuth()
// um valor de texto por campo (o tipo começa na primeira opção); os números só são convertidos ao enviar
function valoresIniciais(): ValoresDosCampos {
  return { ...valoresDosCampos(campos), tipo: campoTipo?.opcoes?.[0]?.valor ?? '' }
}
const valores = ref<ValoresDosCampos>(valoresIniciais())
const descricao = ref('')
const data = ref('')
const avaliacoes = ref<Avaliacao[]>([])
const carregandoDisciplinas = ref(true)
const carregando = ref(false)
const salvando = ref(false)
const erroDisciplinas = ref('')
const erroLista = ref('')
const erroForm = ref('')
const sucesso = ref('')
let consulta = 0
const hoje = new Date().toLocaleDateString('en-CA')
const ordenadas = computed(() => [...avaliacoes.value].sort((a, b) => a.data.localeCompare(b.data) || a.id.localeCompare(b.id)))
const proximas = computed(() => ordenadas.value.filter(item => item.data >= hoje))
const anteriores = computed(() => ordenadas.value.filter(item => item.data < hoje).reverse())

function formatarData(valor: string) {
  return new Date(`${valor}T12:00:00`).toLocaleDateString('pt-BR')
}

async function carregarDisciplinas() {
  carregandoDisciplinas.value = true
  erroDisciplinas.value = ''
  try {
    disciplinas.value = await disciplinasApi.listar()
    if (!disciplinaId.value) disciplinaId.value = disciplinas.value[0]?.id ?? ''
  } catch (erro) {
    erroDisciplinas.value = mensagemDeErro(erro, `Não foi possível carregar ${g.grupo.as} ${termos.grupos}.`)
  } finally {
    carregandoDisciplinas.value = false
  }
}

async function carregarAvaliacoes() {
  const atual = ++consulta
  const id = disciplinaId.value
  avaliacoes.value = []
  erroLista.value = ''
  if (!id) return
  carregando.value = true
  try {
    const resposta = await api.listar(id)
    // Uma resposta antiga não pode substituir a lista do grupo recém-selecionado.
    if (atual === consulta) avaliacoes.value = resposta
  } catch (erro) {
    if (atual === consulta) erroLista.value = mensagemDeErro(erro, `Não foi possível carregar ${g.evento.as} ${termos.eventos}.`)
  } finally {
    if (atual === consulta) carregando.value = false
  }
}

async function cadastrar() {
  if (salvando.value) return
  erroForm.value = ''
  sucesso.value = ''
  if (!disciplinaId.value || !valores.value.tipo || !data.value) {
    erroForm.value = `Selecione ${g.grupo.a} ${termos.grupo}, o tipo e a data.`
    return
  }
  if (!descricao.value.trim() || descricao.value.trim().length > 500) {
    erroForm.value = 'Informe uma descrição de até 500 caracteres.'
    return
  }
  for (const campo of camposExtras) {
    const problema = campo.tipo === 'numero' ? erroDoCampoNumerico(campo, valores.value[campo.chave] ?? '') : ''
    if (problema) {
      erroForm.value = problema
      return
    }
  }
  salvando.value = true
  try {
    const criada = await api.criar({
      disciplinaId: disciplinaId.value,
      tipo: valores.value.tipo,
      descricao: descricao.value.trim(),
      data: data.value,
      ...Object.fromEntries(camposExtras.map(campo => [campo.chave, valorParaApi(campo, valores.value[campo.chave] ?? '')]))
    })
    avaliacoes.value = [...avaliacoes.value, criada]
    descricao.value = ''
    data.value = ''
    valores.value = { ...valoresIniciais(), tipo: valores.value.tipo }
    sucesso.value = `${termos.Evento} cadastrad${g.evento.fim}.`
  } catch (erro) {
    erroForm.value = mensagemDeErro(erro, `Não foi possível cadastrar ${g.evento.a} ${termos.evento}.`)
  } finally {
    salvando.value = false
  }
}

async function descobrirDono() {
  const id = disciplinaId.value
  ehDono.value = null
  if (!id) return
  let dono = false
  try {
    const participantes = await disciplinasApi.listarParticipantes(id)
    dono = participantes.some(p => p.papel === 'DONO' && p.usuarioId === usuario.value?.id)
  } catch {
    dono = false
  }
  if (id === disciplinaId.value) ehDono.value = dono
}

watch(disciplinaId, () => {
  sucesso.value = ''
  erroForm.value = ''
  carregarAvaliacoes()
  void descobrirDono()
})
onMounted(carregarDisciplinas)
</script>

<template>
  <div class="colaboracao">
    <header><h1>{{ termos.EventosEmLista }}</h1><p>{{ aplicacao.textos.eventosSubtitulo }}</p></header>
    <p v-if="sucesso" class="sucesso" role="status">{{ sucesso }}</p>
    <section class="painel">
      <h2>{{ g.evento.Nova }} {{ termos.evento }}</h2>
      <p v-if="carregandoDisciplinas" role="status">Carregando {{ termos.grupos }}…</p>
      <div v-else-if="erroDisciplinas" class="erro" role="alert">
        <p>{{ erroDisciplinas }}</p><button @click="carregarDisciplinas">Tentar novamente</button>
      </div>
      <p v-else-if="!disciplinas.length" class="muted">Você precisa <NuxtLink class="link" to="/disciplinas">criar {{ g.grupo.uma }} {{ termos.grupo }}</NuxtLink> para cadastrar {{ termos.eventos }}.</p>
      <template v-else>
        <label>{{ termos.Grupo }}
          <select :aria-label="termos.Grupo" v-model="disciplinaId" required :disabled="salvando">
            <option v-for="disciplina in disciplinas" :key="disciplina.id" :value="disciplina.id">{{ disciplina.nome }}</option>
          </select>
        </label>
        <p v-if="ehDono === null" class="muted" role="status">Verificando permissões…</p>
        <p v-else-if="!ehDono" class="muted">Só o {{ termos.dono }} {{ g.grupo.da }} {{ termos.grupo }} cadastra {{ termos.eventosEmLista }}. Você pode ver {{ g.evento.as }} {{ termos.eventos }} abaixo.</p>
      <form v-else @submit.prevent="cadastrar">
        <div class="campos">
          <label v-if="campoTipo">{{ campoTipo.rotulo }}<select :aria-label="campoTipo.rotulo" v-model="valores.tipo" required :disabled="salvando"><option v-for="opcao in campoTipo.opcoes" :key="opcao.valor" :value="opcao.valor">{{ opcao.rotulo }}</option></select></label>
          <label>Data<input v-model="data" type="date" required :disabled="salvando" /></label>
          <label v-for="campo in camposExtras" :key="campo.chave">{{ campo.rotulo }}<input v-model="valores[campo.chave]" :type="campo.tipo === 'numero' ? 'number' : 'text'" :min="campo.minimo" :max="campo.limite" :step="campo.tipo === 'numero' ? 1 : undefined" :maxlength="campo.maximo" :disabled="salvando" :placeholder="campo.placeholder" /></label>
        </div>
        <label>Descrição<textarea v-model="descricao" rows="3" maxlength="500" required :disabled="salvando" :placeholder="aplicacao.textos.placeholderDoEvento" /></label>
        <p v-if="erroForm" class="erro" role="alert">{{ erroForm }}</p>
        <div class="acoes"><button type="submit" class="primario" :disabled="salvando || carregando">{{ salvando ? 'Salvando…' : `Cadastrar ${termos.evento}` }}</button></div>
      </form>
      </template>
    </section>
    <section v-if="disciplinaId" class="painel" aria-live="polite">
      <h2>{{ g.evento.Proximas }} {{ termos.eventos }}</h2>
      <p v-if="carregando" role="status">Carregando {{ termos.eventos }}…</p>
      <div v-else-if="erroLista" class="erro" role="alert"><p>{{ erroLista }}</p><button @click="carregarAvaliacoes">Tentar novamente</button></div>
      <template v-else>
        <p v-if="!proximas.length" class="muted">{{ g.evento.Nenhuma }} {{ termos.evento }} futur{{ g.evento.fim }} {{ g.grupo.nesta }} {{ termos.grupo }}.</p>
        <ul v-else class="lista">
          <li v-for="item in proximas" :key="item.id" class="item">
            <div><span class="tipo" :class="{ entrega: item.tipo === 'ENTREGA' }">{{ rotuloDoTipoDoEvento(campos, item) }}</span><p>{{ item.descricao }}<span v-for="extra in extrasDoEvento(campos, item)" :key="extra"> · {{ extra }}</span></p></div>
            <time :datetime="item.data">{{ formatarData(item.data) }}</time>
          </li>
        </ul>
        <details v-if="anteriores.length" class="mt-6">
          <summary class="cursor-pointer font-semibold">{{ termos.Eventos }} anteriores ({{ anteriores.length }})</summary>
          <ul class="lista"><li v-for="item in anteriores" :key="item.id" class="item"><p>{{ rotuloDoTipoDoEvento(campos, item) }} · {{ item.descricao }}<span v-for="extra in extrasDoEvento(campos, item)" :key="extra"> · {{ extra }}</span></p><time :datetime="item.data">{{ formatarData(item.data) }}</time></li></ul>
        </details>
      </template>
    </section>
  </div>
</template>

<style src="~/assets/css/colaboracao.css" />
