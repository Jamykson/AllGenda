<script setup lang="ts">
import type { HorarioRecorrente, Participante } from '~/types/disciplina'

// Os campos exclusivos da aplicação (tópico e local no AllGenda; título, modalidade e arco no RPGenda) vêm do
// config e ficam no índice aberto.
interface Aula {
  id: string
  data: string
  horario: string
  recorrente?: boolean
  cancelada?: boolean
  anotacoes?: number
  [campoDaAplicacao: string]: unknown
}

const props = defineProps<{
  disciplinaId: string
  cor?: string
  disciplinaNome?: string
}>()

const { $api } = useNuxtApp()
const { listarParticipantes } = useDisciplinas()
const { recorrencias, carregar: carregarRecorrencias } = useRecorrencias()
const { atualizarAula, excluirAula } = useAulas()
const { cadastrarAulaRecorrente } = useAnotacoes()
const { usuario } = useAuth()
const { aplicacao, termos, g, corPadrao } = useAplicacao()
const campos = aplicacao.camposDoEncontro
// uma aplicação com campo obrigatório no encontro (o título da sessão) não cria o encontro da recorrência
// "no escuro": o dono preenche o formulário primeiro
const exigeFormularioParaCriar = campos.some(campo => campo.obrigatorio)
const aulas = ref<Aula[]>([])
const carregando = ref(true)
const erro = ref('')

// só o dono edita, cancela e exclui aulas
const ehDono = ref(false)
const editandoId = ref<string | null>(null)
const rascunho = reactive({ data: '', horario: '', campos: valoresDosCampos(campos) as ValoresDosCampos })
const ocupadaId = ref<string | null>(null)
const erroAcao = ref('')

async function descobrirDono() {
  try {
    const participantes: Participante[] = await listarParticipantes(props.disciplinaId)
    ehDono.value = participantes.some(p => p.papel === 'DONO' && p.usuarioId === usuario.value?.id)
  }
  catch {
    ehDono.value = false
  }
}

// editar e excluir só valem para aulas que já existem no backend; uma ocorrência da recorrência ainda
// não existe, e só pode ser cancelada (o que a cadastra já marcada como cancelada)
function podeAgir(aula: Aula) {
  return ehDono.value && !aula.recorrente
}

function comecarEdicao(aula: Aula) {
  rascunho.data = aula.data
  rascunho.horario = aula.horario
  rascunho.campos = valoresDosCampos(campos, aula)
  erroAcao.value = ''
  editandoId.value = aula.id
}

// o título do encontro nas listas e na ordenação ("tópico" da aula, "título" da sessão)
function titulo(aula: Aula) {
  return tituloDoEncontro(campos, aula, termos.Encontro)
}

function detalhes(aula: Aula) {
  return detalhesDoEncontro(campos, aula)
}

async function salvarEdicao(aula: Aula) {
  if (!rascunho.data || !rascunho.horario.trim()) {
    erroAcao.value = 'Data e horário são obrigatórios.'
    return
  }
  if (faltaCampoObrigatorio(campos, rascunho.campos)) {
    erroAcao.value = `Informe ${frasePedindoCampos(campos)} ${g.encontro.da} ${termos.encontro}.`
    return
  }
  ocupadaId.value = aula.id
  erroAcao.value = ''
  try {
    if (aula.recorrente) {
      // a ocorrência da recorrência ainda não existe: o formulário a cria, com a data e o horário dela
      const criada = await cadastrarAulaRecorrente({
        id: aula.id,
        data: rascunho.data,
        horario: rascunho.horario.trim(),
        recorrente: true,
        disciplinaId: props.disciplinaId
      }, rascunho.campos)
      Object.assign(aula, criada, { recorrente: false })
    }
    else {
      // campos de texto opcionais: texto vazio limpa o campo
      const atualizada = await atualizarAula<Aula>(aula.id, {
        data: rascunho.data,
        horario: rascunho.horario.trim(),
        ...Object.fromEntries(campos.map(campo => [campo.chave, valorParaEdicao(campo, rascunho.campos[campo.chave] ?? '')]))
      })
      Object.assign(aula, atualizada)
    }
    ordenar()
    editandoId.value = null
  }
  catch (err) {
    console.error('[aulas] falha ao editar:', err)
    erroAcao.value = mensagemDeErro(err, `Não foi possível salvar ${g.encontro.a} ${termos.encontro}.`)
  }
  finally {
    ocupadaId.value = null
  }
}

// uma ocorrência da recorrência ainda não existe no backend: o dono a cria (só ele pode). Com campos
// obrigatórios, abre o formulário; sem eles, cria direto.
async function criarAula(aula: Aula) {
  if (exigeFormularioParaCriar) {
    comecarEdicao(aula)
    return
  }
  ocupadaId.value = aula.id
  erroAcao.value = ''
  try {
    const criada = await cadastrarAulaRecorrente({
      id: aula.id,
      data: aula.data,
      horario: aula.horario,
      recorrente: true,
      disciplinaId: props.disciplinaId
    })
    Object.assign(aula, criada, { recorrente: false })
  }
  catch (err) {
    console.error('[aulas] falha ao criar a aula:', err)
    erroAcao.value = mensagemDeErro(err, `Não foi possível criar ${g.encontro.a} ${termos.encontro}.`)
  }
  finally {
    ocupadaId.value = null
  }
}

// cancelar não apaga nada: a aula e as anotações continuam, só ficam marcadas
async function alternarCancelamento(aula: Aula) {
  const cancelando = !aula.cancelada
  if (cancelando && !window.confirm(`Cancelar ${g.encontro.esta} ${termos.encontro}? ${g.encontro.Ela} continua na lista, marcad${g.encontro.fim} como cancelad${g.encontro.fim}, com as anotações.`)) {
    return
  }
  ocupadaId.value = aula.id
  erroAcao.value = ''
  try {
    let idDaAula = aula.id
    if (aula.recorrente) {
      const criada = await cadastrarAulaRecorrente({
        id: aula.id,
        data: aula.data,
        horario: aula.horario,
        recorrente: true,
        disciplinaId: props.disciplinaId
      })
      idDaAula = criada.id
    }
    const atualizada = await atualizarAula<Aula>(idDaAula, { cancelada: cancelando })
    Object.assign(aula, atualizada, { recorrente: false })
  }
  catch (err) {
    console.error('[aulas] falha ao cancelar:', err)
    erroAcao.value = mensagemDeErro(err, `Não foi possível alterar o cancelamento ${g.encontro.da} ${termos.encontro}.`)
  }
  finally {
    ocupadaId.value = null
  }
}

// excluir apaga a aula com todas as anotações (inclusive as privadas) e imagens; o dono é avisado antes
async function excluir(aula: Aula) {
  const notas = aula.anotacoes ?? 0
  const aviso = notas > 0
    ? `Ela tem ${notas} ${notas === 1 ? 'anotação' : 'anotações'} do grupo, que serão apagadas junto com as anotações privadas e as imagens. `
    : `As anotações privadas e as imagens ${g.encontro.da} ${termos.encontro} também serão apagadas. `
  if (!window.confirm(`Excluir ${g.encontro.esta} ${termos.encontro}? ${aviso}Isso não pode ser desfeito. Para só avisar que não vai acontecer, use "Cancelar ${termos.encontro}".`)) {
    return
  }
  ocupadaId.value = aula.id
  erroAcao.value = ''
  try {
    await excluirAula(aula.id)
    aulas.value = aulas.value.filter(item => item.id !== aula.id)
  }
  catch (err) {
    console.error('[aulas] falha ao excluir:', err)
    erroAcao.value = mensagemDeErro(err, `Não foi possível excluir ${g.encontro.a} ${termos.encontro}.`)
  }
  finally {
    ocupadaId.value = null
  }
}

function ordenar() {
  aulas.value = [...aulas.value].sort((aulaA, aulaB) =>
    aulaA.data.localeCompare(aulaB.data)
    || minutosInicio(aulaA.horario) - minutosInicio(aulaB.horario)
    || titulo(aulaA).localeCompare(titulo(aulaB), 'pt-BR')
  )
}

// as ocorrências recorrentes não guardam a disciplina, que a página da aula precisa para cadastrá-las no backend
function abrirAula(aula: Aula) {
  navigateTo(rotaDaAula({ ...aula, disciplinaId: props.disciplinaId }))
}

function minutosInicio(horario: string) {
  const correspondencia = /(?:^|\s)(\d{1,2}):(\d{2})/.exec(horario)
  if (!correspondencia) return Number.MAX_SAFE_INTEGER

  return Number(correspondencia[1]) * 60 + Number(correspondencia[2])
}

const aulasOrdenadas = computed(() =>
  [...aulas.value].sort((aulaA, aulaB) =>
    aulaA.data.localeCompare(aulaB.data)
    || minutosInicio(aulaA.horario) - minutosInicio(aulaB.horario)
    || titulo(aulaA).localeCompare(titulo(aulaB), 'pt-BR')
  )
)

function formatarData(data: string) {
  const [ano, mes, dia] = data.split('-').map(Number)
  if (!ano || !mes || !dia) return data

  const partes = new Intl.DateTimeFormat('pt-BR', {
    weekday: 'short',
    day: 'numeric',
    month: 'long',
    year: 'numeric'
  }).formatToParts(new Date(ano, mes - 1, dia))

  return partes.map((parte) => {
    if (parte.type !== 'weekday') return parte.value
    return `${parte.value.charAt(0).toUpperCase()}${parte.value.slice(1)}`
  }).join('')
}

function corMaisClara(cor: string) {
  const correspondencia = /^#?([\da-f]{2})([\da-f]{2})([\da-f]{2})$/i.exec(cor)
  if (!correspondencia) return '#e2e8f0'

  const [r, g, b] = correspondencia.slice(1).map(canal => Number.parseInt(canal, 16))
  const fator = 0.72

  const rClaro = Math.round(r + (255 - r) * fator)
  const gClaro = Math.round(g + (255 - g) * fator)
  const bClaro = Math.round(b + (255 - b) * fator)

  return `rgb(${rClaro}, ${gClaro}, ${bClaro})`
}

function aulaJaOcorrida(data: string) {
  const dataAula = new Date(`${data}T00:00:00`)
  const hoje = new Date()
  hoje.setHours(0, 0, 0, 0)

  return dataAula < hoje
}

function horaInicio(horario: string) {
  const correspondencia = /^(\d{1,2}:\d{2})/.exec(horario)
  return correspondencia ? correspondencia[1] : horario
}

function estiloAula(aula: Aula) {
  const corBase = props.cor || corPadrao
  const jaOcorrida = aulaJaOcorrida(aula.data)

  if (!jaOcorrida) {
    return {
      background: 'transparent',
      borderColor: '#e2e8f0',
      color: '#0f172a'
    }
  }

  const corFundo = corMaisClara(corBase)

  return {
    background: corFundo,
    borderColor: corFundo,
    color: '#0f172a'
  }
}

function gerarOcorrencias(horario: HorarioRecorrente): Aula[] {
  if (
    !Array.isArray(horario.dias)
    || horario.dias.length === 0
    || !horario.dataInicio
    || !horario.dataFim
    || !horario.horaInicio
    || !horario.horaFim
  ) {
    return []
  }

  const inicio = new Date(`${horario.dataInicio}T00:00:00`)
  const fim = new Date(`${horario.dataFim}T00:00:00`)
  if (Number.isNaN(inicio.getTime()) || Number.isNaN(fim.getTime()) || inicio > fim) {
    return []
  }

  const ocorrencias: Aula[] = []
  const data = new Date(inicio)

  while (data <= fim) {
    const chaveData = [
      data.getFullYear(),
      String(data.getMonth() + 1).padStart(2, '0'),
      String(data.getDate()).padStart(2, '0')
    ].join('-')

    // dia da semana, período e frequência (semanal ou quinzenal) vêm da recorrência salva no backend
    if (ocorreNoDia(horario, chaveData)) {
      ocorrencias.push({
        id: `recorrente-${props.disciplinaId}-${chaveData}`,
        data: chaveData,
        horario: `${horario.horaInicio} – ${horario.horaFim}`,
        recorrente: true
      })
    }

    data.setDate(data.getDate() + 1)
  }

  return ocorrencias
}

async function carregarAulas() {
  carregando.value = true
  erro.value = ''
  aulas.value = []

  try {
    const resposta = await $api.get<Aula[]>('/api/aulas', {
      params: { disciplinaId: props.disciplinaId }
    })
    aulas.value = resposta.data
  }
  catch (error) {
    console.error('[disciplinas] erro ao carregar aulas:', error)
    erro.value = `Não foi possível carregar ${g.encontro.as} ${termos.encontros} cadastrad${g.encontro.fim}s.`
  }

  await carregarRecorrencias()
  const horario: HorarioRecorrente | undefined = recorrencias.value[props.disciplinaId]
  if (horario) {
    const ocorrencias = gerarOcorrencias(horario)
    const chavesExistentes = new Set(
      aulas.value.map(aula => `${aula.data}|${minutosInicio(aula.horario)}`)
    )
    aulas.value.push(...ocorrencias.filter(aula =>
      !chavesExistentes.has(`${aula.data}|${minutosInicio(aula.horario)}`)
    ))
  }

  aulas.value = [...aulas.value].sort((aulaA, aulaB) =>
    aulaA.data.localeCompare(aulaB.data)
    || minutosInicio(aulaA.horario) - minutosInicio(aulaB.horario)
    || titulo(aulaA).localeCompare(titulo(aulaB), 'pt-BR')
  )

  carregando.value = false
}

onMounted(() => {
  carregarAulas()
  descobrirDono()
})

// o dono mexeu na recorrência (no mesmo modal): as ocorrências são geradas de novo
watch(() => recorrencias.value[props.disciplinaId], (nova, antiga) => {
  if (nova !== antiga && !carregando.value) carregarAulas()
})
</script>

<template>
  <section
    class="lista-aulas"
    :class="{ 'com-nome-disciplina': props.disciplinaNome }"
    aria-labelledby="titulo-aulas-disciplina"
  >
    <header class="cabecalho-aulas">
      <div>
        <h3 v-if="!props.disciplinaNome" id="titulo-aulas-disciplina">{{ termos.Encontros }}</h3>
        <p v-if="!carregando && !erro">
          <template v-if="props.disciplinaNome">{{ props.disciplinaNome }} • </template>
          {{ aulas.length }} {{ aulas.length === 1 ? `${termos.encontro} cadastrad${g.encontro.fim}` : `${termos.encontros} cadastrad${g.encontro.fim}s` }}
        </p>
      </div>
    </header>

    <p v-if="carregando" class="estado-aulas" role="status">
      Carregando {{ termos.encontros }}...
    </p>

    <div v-if="!carregando && erro" class="estado-erro" role="alert">
      <span>{{ erro }} As recorrências locais ainda são exibidas abaixo.</span>
      <button type="button" @click="carregarAulas">Tentar novamente</button>
    </div>

    <p v-if="!carregando && !aulasOrdenadas.length" class="estado-aulas">
      {{ g.encontro.Nenhuma }} {{ termos.encontro }} cadastrad{{ g.encontro.fim }}.
    </p>

    <p v-if="erroAcao" class="estado-erro" role="alert">{{ erroAcao }}</p>

    <ol v-if="!carregando && aulasOrdenadas.length" class="itens-aulas">
      <li
        v-for="aula in aulasOrdenadas"
        :key="aula.id"
        class="item-aula"
        :class="{ cancelada: aula.cancelada }"
        tabindex="0"
        :style="estiloAula(aula)"
        @click="editandoId !== aula.id && abrirAula(aula)"
        @keydown.enter.self.prevent="abrirAula(aula)"
        @keydown.space.self.prevent="abrirAula(aula)"
      >
        <form v-if="editandoId === aula.id" class="edicao-aula" @click.stop @submit.prevent="salvarEdicao(aula)">
          <input v-model="rascunho.data" type="date" :aria-label="`Data ${g.encontro.da} ${termos.encontro}`" :disabled="ocupadaId === aula.id">
          <input v-model="rascunho.horario" type="text" :aria-label="`Horário ${g.encontro.da} ${termos.encontro}`" placeholder="08:00" :disabled="ocupadaId === aula.id">
          <template v-for="campo in campos" :key="campo.chave">
            <select
              v-if="campo.tipo === 'selecao'"
              v-model="rascunho.campos[campo.chave]"
              :aria-label="`${campo.rotulo} ${g.encontro.da} ${termos.encontro}`"
              :disabled="ocupadaId === aula.id"
            >
              <option value="" disabled>{{ campo.rotulo }}</option>
              <option v-for="opcao in campo.opcoes" :key="opcao.valor" :value="opcao.valor">{{ opcao.rotulo }}</option>
            </select>
            <input
              v-else
              v-model="rascunho.campos[campo.chave]"
              type="text"
              :maxlength="campo.maximo"
              :aria-label="`${campo.rotulo} ${g.encontro.da} ${termos.encontro}`"
              :placeholder="campo.placeholder ?? campo.rotulo"
              :disabled="ocupadaId === aula.id"
            >
          </template>
          <div class="acoes-aula">
            <button type="submit" :disabled="ocupadaId === aula.id">{{ aula.recorrente ? `Criar ${termos.encontro}` : 'Salvar' }}</button>
            <button type="button" :disabled="ocupadaId === aula.id" @click="editandoId = null">Cancelar edição</button>
          </div>
        </form>

        <template v-else>
          <div class="bloco-data">
            <span class="hora-inicio">{{ horaInicio(aula.horario) }}</span>
            <time class="data-aula" :datetime="aula.data">
              {{ formatarData(aula.data) }}
            </time>
          </div>
          <div class="detalhes-aula">
            <strong>{{ titulo(aula) }}</strong>
            <span v-if="detalhes(aula).length" class="local-aula">{{ detalhes(aula).join(' · ') }}</span>
            <span v-if="aula.cancelada" class="selo-cancelada">Cancelada</span>
            <span v-if="aula.recorrente && !ehDono" class="local-aula">Ainda não aberta pelo {{ termos.dono }}</span>
          </div>
          <div v-if="ehDono" class="acoes-aula" @click.stop @keydown.stop>
            <button v-if="aula.recorrente" type="button" :disabled="ocupadaId === aula.id" @click="criarAula(aula)">Criar {{ termos.encontro }}</button>
            <button v-if="podeAgir(aula)" type="button" :disabled="ocupadaId === aula.id" @click="comecarEdicao(aula)">Editar</button>
            <!-- cancelar uma ocorrência que ainda não existe a cria já cancelada: sem campos obrigatórios a criar, só depois de criada -->
            <button
              v-if="!(aula.recorrente && exigeFormularioParaCriar)"
              type="button"
              :disabled="ocupadaId === aula.id"
              @click="alternarCancelamento(aula)"
            >
              {{ aula.cancelada ? 'Reativar' : `Cancelar ${termos.encontro}` }}
            </button>
            <button v-if="podeAgir(aula)" type="button" class="perigo" :disabled="ocupadaId === aula.id" @click="excluir(aula)">Excluir</button>
          </div>
        </template>
      </li>
    </ol>
  </section>
</template>

<style scoped>
.local-aula {
  color: #64748b;
  font-size: 12px;
}

.lista-aulas {
  margin-top: 24px;
  padding-top: 20px;
  border-top: 1px solid #e2e8f0;
}

.cabecalho-aulas {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.cabecalho-aulas h3 {
  color: #0f172a;
  font-size: 16px;
  font-weight: 700;
}

.cabecalho-aulas p,
.estado-aulas {
  margin-top: 4px;
  color: #64748b;
  font-size: 13px;
}

.itens-aulas {
  display: grid;
  gap: 8px;
  max-height: 280px;
  overflow-y: auto;
  scrollbar-width: thin;
  scrollbar-color: #cbd5e1 transparent;
  padding: 0;
  list-style: none;
}

.itens-aulas::-webkit-scrollbar {
  width: 7px;
  height: 7px;
}

.itens-aulas::-webkit-scrollbar-track {
  background: transparent;
}

.itens-aulas::-webkit-scrollbar-thumb {
  border-radius: 999px;
  background: #cbd5e1;
}

.itens-aulas::-webkit-scrollbar-thumb:hover {
  background: #94a3b8;
}

.item-aula {
  display: grid;
  grid-template-columns: minmax(120px, 170px) minmax(0, 1fr) auto;
  align-items: center;
  gap: 12px;
  padding: 12px 14px;
  border: 1px solid rgba(15, 23, 42, 0.08);
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.78);
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.04);
  cursor: pointer;
  transition: transform 120ms ease, box-shadow 120ms ease;
}

.item-aula.cancelada .detalhes-aula strong,
.item-aula.cancelada .bloco-data {
  text-decoration: line-through;
  opacity: 0.6;
}

.selo-cancelada {
  margin-left: 8px;
  padding: 1px 8px;
  border-radius: 999px;
  background: #fee2e2;
  color: #991b1b;
  font-size: 11px;
  font-weight: 600;
}

.acoes-aula {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.acoes-aula button {
  padding: 3px 8px;
  border: 1px solid #cbd5e1;
  border-radius: 5px;
  background: #fff;
  color: #334155;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
}

.acoes-aula button.perigo {
  border-color: #fecaca;
  color: #b91c1c;
}

.edicao-aula {
  display: flex;
  grid-column: 1 / -1;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.edicao-aula input {
  min-width: 0;
  height: 30px;
  padding: 0 8px;
  border: 1px solid #cbd5e1;
  border-radius: 5px;
  font: inherit;
  font-size: 13px;
}

.edicao-aula input[aria-label="Tópico da aula"] {
  flex: 1 1 160px;
}

.item-aula:hover {
  transform: translateY(-1px);
  box-shadow: 0 6px 18px rgba(15, 23, 42, 0.06);
}

.item-aula:focus-visible {
  outline: 2px solid rgba(37, 99, 235, 0.7);
  outline-offset: 2px;
}

.bloco-data {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 3px;
  min-height: 32px;
}

.hora-inicio {
  color: rgba(15, 23, 42, 0.95);
  font-size: 13px;
  font-weight: 800;
  line-height: 1.1;
}

.data-aula {
  color: rgba(15, 23, 42, 0.72);
  font-size: 10px;
  font-weight: 700;
  line-height: 1.3;
}

.detalhes-aula {
  display: flex;
  min-width: 0;
  align-items: center;
  justify-content: flex-start;
}

.detalhes-aula strong {
  overflow-wrap: anywhere;
  color: #0f172a;
  font-size: 14px;
  font-weight: 700;
  line-height: 1.3;
}

.estado-erro {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  color: #b91c1c;
  font-size: 13px;
}

.estado-erro button {
  flex: 0 0 auto;
  border: 0;
  background: transparent;
  color: #1d4ed8;
  font-weight: 600;
  cursor: pointer;
}

@media (max-width: 520px) {
  .item-aula {
    grid-template-columns: minmax(0, 1fr);
    gap: 8px;
    padding: 12px 12px 10px;
  }

  .bloco-data {
    min-height: auto;
  }

  .detalhes-aula {
    align-items: flex-start;
  }

  .detalhes-aula strong {
    font-size: 13px;
  }
}
</style>