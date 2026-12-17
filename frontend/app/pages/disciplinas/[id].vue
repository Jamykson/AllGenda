<template>
  <div class="pagina-disciplina">
    <div class="conteudo-pagina">
      <NuxtLink to="/disciplinas" class="voltar-disciplinas">
        &larr; {{ termos.Grupos }}
      </NuxtLink>

      <h1 class="titulo-disciplina">
        {{ disciplina ? aplicacao.rotuloDoGrupo(disciplina) : 'Carregando...' }}
      </h1>

      <dl v-if="disciplina && aplicacao.camposDoGrupo.some(campo => disciplina?.[campo.chave])" class="dados-disciplina" :aria-label="`Dados ${g.grupo.da} ${termos.grupo}`">
        <template v-for="campo in aplicacao.camposDoGrupo" :key="campo.chave"><div v-if="rotuloDoValor(campo, disciplina[campo.chave])"><dt>{{ campo.rotulo }}</dt><dd>{{ rotuloDoValor(campo, disciplina[campo.chave]) }}</dd></div></template>
      </dl>

      <p v-if="disciplina?.descricao" class="descricao-disciplina">
        {{ disciplina.descricao }}
      </p>

      <RecomendacoesCard :disciplina-id="disciplinaId" @perguntar="perguntarNoAssistente($event.pergunta, $event.encontroId)" />
      <p v-if="erroAssistente" class="erro-formulario" role="alert">{{ erroAssistente }}</p>

      <nav class="links-anotacoes" :aria-label="`Anotações ${g.grupo.da} ${termos.grupo}`">
        <NuxtLink :to="{ path: '/pesquisar', query: { disciplinaId } }" class="link-anotacoes">
          Ver anotações
        </NuxtLink>
        <NuxtLink :to="{ path: '/pesquisar', query: { disciplinaId, autor: 'colegas' } }" class="link-anotacoes">
          Anotações dos {{ termos.participantes }}
        </NuxtLink>
      </nav>

      <form v-if="ehDono" @submit.prevent="cadastrar" class="formulario-aula">
        <div class="campo-formulario">
          <label class="campo-label">Data</label>
          <input
            v-model="data"
            type="date"
            class="campo-input"
            :class="erro ? 'com-erro' : ''"
          />
        </div>
        <div class="campo-formulario">
          <label class="campo-label">Horário</label>
          <input
            v-model="horario"
            type="text"
            placeholder="ex: 08:50 - 10:30"
            class="campo-input"
            :class="erro ? 'com-erro' : ''"
          />
        </div>
        <div v-for="campo in aplicacao.camposDoEncontro" :key="campo.chave" class="campo-formulario">
          <label class="campo-label">{{ campo.rotulo }}{{ campo.obrigatorio ? '' : ' (opcional)' }}</label>
          <select v-if="campo.tipo === 'selecao'" v-model="valoresDaAula[campo.chave]" class="campo-input">
            <option value="" disabled>Selecione</option>
            <option v-for="opcao in campo.opcoes" :key="opcao.valor" :value="opcao.valor">{{ opcao.rotulo }}</option>
          </select>
          <input
            v-else
            v-model="valoresDaAula[campo.chave]"
            type="text"
            :maxlength="campo.maximo"
            :placeholder="campo.placeholder"
            class="campo-input"
          />
        </div>
        <p v-if="erro" class="erro-formulario">{{ erro }}</p>
        <button
          type="submit"
          :disabled="salvando"
          class="botao-salvar"
        >
          {{ salvando ? 'Salvando...' : 'Salvar' }}
        </button>
      </form>

      <section class="lista-aulas">
        <h2 class="titulo-aulas">{{ termos.Encontros }} cadastrad{{ g.encontro.fim }}s</h2>
        <p v-if="carregando" class="estado-lista">Carregando...</p>
        <p v-else-if="aulasOrdenadas.length === 0" class="estado-lista">
          {{ g.encontro.Nenhuma }} {{ termos.encontro }} cadastrad{{ g.encontro.fim }} ainda.
        </p>
        <ul v-else class="itens-aulas">
          <li v-for="a in aulasOrdenadas" :key="a.id" class="item-aula">
            <NuxtLink
              :to="`/aulas/${a.id}`"
              class="link-aula"
            >
              <span class="data-aula">{{ a.data }}</span>
              <span class="detalhe-aula"> · {{ a.horario }}</span>
              <span> — {{ tituloDoEncontro(aplicacao.camposDoEncontro, a, termos.Encontro) }}</span>
              <span v-if="detalhesDoEncontro(aplicacao.camposDoEncontro, a).length" class="detalhe-aula"> · {{ detalhesDoEncontro(aplicacao.camposDoEncontro, a).join(' · ') }}</span>
            </NuxtLink>
          </li>
        </ul>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
// os campos exclusivos da aplicação (código, sistema, tópico, título...) vêm do config e entram pelo índice aberto
interface Disciplina {
  id: string
  nome: string
  descricao?: string | null
  [campoDaAplicacao: string]: unknown
}

interface Aula {
  id: string
  data: string
  horario: string
  disciplinaNome: string
  [campoDaAplicacao: string]: unknown
}

const route = useRoute()
const disciplinaId = route.params.id as string

const { $api } = useNuxtApp()
const { aplicacao, termos, g } = useAplicacao()
const { listarParticipantes } = useDisciplinas()
const { usuario } = useAuth()

// só o dono da disciplina cadastra aulas
const ehDono = ref(false)

const disciplina = ref<Disciplina | null>(null)
const data = ref('')
const horario = ref('')
// os campos exclusivos do encontro (tópico e local no AllGenda), um valor de texto por campo
const valoresDaAula = ref<ValoresDosCampos>(valoresDosCampos(aplicacao.camposDoEncontro))
const erro = ref('')
const erroAssistente = ref('')
const salvando = ref(false)
const carregando = ref(true)
const aulas = ref<Aula[]>([])

const aulasOrdenadas = computed(() =>
  [...aulas.value].sort((a, b) => {
    if (a.data !== b.data) return a.data.localeCompare(b.data)
    return a.horario.localeCompare(b.horario)
  })
)

async function carregarDisciplina() {
  const { data: resp } = await $api.get<Disciplina>(`/api/disciplinas/${disciplinaId}`)
  disciplina.value = resp
}

async function listarAulas() {
  carregando.value = true
  try {
    const { data: resp } = await $api.get<Aula[]>('/api/aulas', {
      params: { disciplinaId }
    })
    aulas.value = resp
  } catch (err) {
    console.error('[aulas] falha ao listar:', err)
  } finally {
    carregando.value = false
  }
}

async function cadastrar() {
  if (!data.value || !horario.value.trim()) {
    erro.value = 'Data e horário são obrigatórios.'
    return
  }
  if (faltaCampoObrigatorio(aplicacao.camposDoEncontro, valoresDaAula.value)) {
    erro.value = `Informe ${frasePedindoCampos(aplicacao.camposDoEncontro)} ${g.encontro.da} ${termos.encontro}.`
    return
  }
  erro.value = ''
  salvando.value = true
  try {
    const { data: nova } = await $api.post<Aula>('/api/aulas', {
      disciplinaId,
      data: data.value,
      horario: horario.value.trim(),
      ...Object.fromEntries(aplicacao.camposDoEncontro.map(campo => [campo.chave, valorParaApi(campo, valoresDaAula.value[campo.chave] ?? '')]))
    })
    aulas.value.push(nova)
    data.value = ''
    horario.value = ''
    valoresDaAula.value = valoresDosCampos(aplicacao.camposDoEncontro)
  } catch (err) {
    console.error('[aulas] falha ao cadastrar:', err)
    erro.value = 'Não foi possível salvar. Tente novamente.'
  } finally {
    salvando.value = false
  }
}

// O assistente fica na página de uma aula (e responde com o material de toda a disciplina). A pergunta
// vai pela URL, para a página abrir o assistente com ela escrita. Sem aula indicada, vai para a última
// aula que já aconteceu (ou a primeira, se nenhuma aconteceu).
async function perguntarNoAssistente(pergunta: string | null, encontroId: string | null) {
  if (!pergunta) return
  const hoje = new Date().toLocaleDateString('en-CA')
  const passadas = aulasOrdenadas.value.filter(aula => aula.data <= hoje)
  const aula = encontroId
    ? { id: encontroId }
    : (passadas.at(-1) ?? aulasOrdenadas.value[0])
  if (!aula) {
    erroAssistente.value = `Cadastre ${g.encontro.uma} ${termos.encontro} para usar o ${aplicacao.textos.assistente.toLowerCase()}.`
    return
  }
  await navigateTo({ path: `/aulas/${aula.id}`, query: { pergunta } })
}

async function descobrirDono() {
  try {
    const participantes = await listarParticipantes(disciplinaId)
    ehDono.value = participantes.some(p => p.papel === 'DONO' && p.usuarioId === usuario.value?.id)
  } catch {
    ehDono.value = false
  }
}

onMounted(() => {
  carregarDisciplina()
  listarAulas()
  descobrirDono()
})
</script>

<style scoped>
.pagina-disciplina {
  width: 100%;
}

.conteudo-pagina {
  display: grid;
  width: min(100%, 760px);
  gap: 12px;
  margin: 0 auto;
}

.voltar-disciplinas {
  width: fit-content;
  color: #2563eb;
  font-size: 12px;
  font-weight: 600;
  text-decoration: none;
}

.voltar-disciplinas:hover {
  color: #1d4ed8;
  text-decoration: underline;
}

.titulo-disciplina {
  color: #1f2937;
  font-size: 20px;
  font-weight: 700;
  overflow-wrap: anywhere;
}

.descricao-disciplina {
  margin: -4px 0 0;
  color: #64748b;
  font-size: 14px;
  line-height: 1.5;
  overflow-wrap: anywhere;
  white-space: pre-line;
}

.links-anotacoes {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.link-anotacoes {
  display: inline-flex;
  min-height: 32px;
  align-items: center;
  padding: 0 12px;
  border: 1px solid #e5e7eb;
  border-radius: 7px;
  background: #fff;
  color: #334155;
  font-size: 13px;
  font-weight: 500;
  text-decoration: none;
}

.link-anotacoes:hover {
  border-color: #cbd5e1;
  background: #f8fafc;
  color: #1d4ed8;
}

.formulario-aula,
.lista-aulas {
  display: grid;
  gap: 12px;
  padding: 16px;
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  background: #fff;
}

.campo-formulario {
  display: grid;
  gap: 5px;
}

.campo-label,
.titulo-aulas {
  color: #334155;
  font-size: 12px;
  font-weight: 650;
}

.campo-input {
  width: 100%;
  min-height: 36px;
  padding: 7px 9px;
  border: 1px solid #cbd5e1;
  border-radius: 6px;
  background: #fff;
  color: #1f2937;
  font: inherit;
  font-size: 13px;
}

.campo-input:focus {
  border-color: #2563eb;
  outline: 2px solid rgb(37 99 235 / 12%);
}

.campo-input.com-erro {
  border-color: #dc2626;
}

.erro-formulario {
  color: #b91c1c;
  font-size: 12px;
}

.botao-salvar {
  min-height: 36px;
  justify-self: start;
  padding: 0 14px;
  border: 1px solid #2563eb;
  border-radius: 6px;
  background: #2563eb;
  color: #fff;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}

.botao-salvar:hover:not(:disabled) {
  background: #1d4ed8;
}

.botao-salvar:disabled {
  cursor: not-allowed;
  opacity: 0.55;
}

.itens-aulas {
  padding: 0;
  list-style: none;
}

.item-aula + .item-aula {
  border-top: 1px solid #eef2f7;
}

.link-aula {
  display: block;
  padding: 9px 8px;
  border-radius: 6px;
  color: #334155;
  font-size: 13px;
  text-decoration: none;
}

.link-aula:hover {
  background: #f8fafc;
}

.data-aula {
  color: #1f2937;
  font-weight: 600;
}

.detalhe-aula,
.estado-lista {
  color: #64748b;
}

.estado-lista {
  font-size: 13px;
}

.link-aula:focus-visible,
.voltar-disciplinas:focus-visible,
.link-anotacoes:focus-visible,
.botao-salvar:focus-visible {
  outline: 2px solid #2563eb;
  outline-offset: 2px;
}

.dados-disciplina {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 24px;
  margin: 0;
  color: #334155;
  font-size: 13px;
}

.dados-disciplina dt {
  color: #64748b;
  font-size: 11px;
  font-weight: 600;
  text-transform: uppercase;
}

.dados-disciplina dd {
  margin: 0;
}
</style>