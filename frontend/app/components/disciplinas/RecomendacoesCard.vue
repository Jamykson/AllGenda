<script setup lang="ts">
import type { Recomendacao } from '~/types/recomendacao'

const { aplicacao, termos } = useAplicacao()

// Cartão "Recomendações": até quatro sugestões de estudo que o backend monta para a disciplina (e, na página
// de uma aula, para ela). Cada uma tem um botão que depende da ação:
// - perguntar ao assistente: avisa a página (evento "perguntar"), que abre o assistente com a pergunta já
//   escrita; a pessoa confirma o envio;
// - abrir aula: vai para a página da aula; sem encontroId, é uma aula da recorrência que o dono ainda não
//   criou, e a página dela mostra o botão de criar;
// - só informa (como o lembrete de anotar a aula): aparece o texto, sem botão.

const props = defineProps<{
  disciplinaId: string
  // a aula da página atual, quando a pessoa está numa
  aulaId?: string | null
}>()

const emit = defineEmits<{
  perguntar: [recomendacao: Recomendacao]
}>()

const { listar } = useRecomendacoes()
const { recorrencias, carregar: carregarRecorrencias } = useRecorrencias()

const recomendacoes = ref<Recomendacao[]>([])
const carregando = ref(true)
const erro = ref('')

async function carregar() {
  carregando.value = true
  erro.value = ''
  try {
    recomendacoes.value = await listar(props.disciplinaId, props.aulaId)
  }
  catch (err) {
    console.error('[recomendacoes] falha ao carregar:', err)
    erro.value = mensagemDeErro(err, 'Não foi possível carregar as recomendações.')
  }
  finally {
    carregando.value = false
  }
}

function rotuloDoBotao(recomendacao: Recomendacao) {
  switch (recomendacao.acao) {
    case 'PERGUNTAR_AO_ASSISTENTE': return `Perguntar ao ${aplicacao.textos.assistente.toLowerCase()}`
    case 'ABRIR_ENCONTRO': return recomendacao.encontroId ? `Abrir ${termos.encontro}` : `Criar ${termos.encontro}`
    default: return ''
  }
}

async function agir(recomendacao: Recomendacao) {
  if (recomendacao.acao === 'PERGUNTAR_AO_ASSISTENTE') {
    emit('perguntar', recomendacao)
    return
  }
  if (recomendacao.encontroId) {
    await navigateTo(`/aulas/${recomendacao.encontroId}`)
    return
  }
  // aula da recorrência que ainda não existe: abre a página dela, onde o dono a cria
  if (recomendacao.acao === 'ABRIR_ENCONTRO' && recomendacao.data) {
    await carregarRecorrencias()
    const horario = recorrencias.value[props.disciplinaId]
    if (horario) {
      await navigateTo(rotaDaAula({
        id: `recorrente-${props.disciplinaId}-${recomendacao.data}`,
        data: recomendacao.data,
        horario: `${horario.horaInicio} – ${horario.horaFim}`,
        recorrente: true,
        disciplinaId: props.disciplinaId
      }))
    }
  }
}

onMounted(carregar)
watch(() => [props.disciplinaId, props.aulaId], carregar)

defineExpose({ carregar })
</script>

<template>
  <section class="recomendacoes" aria-labelledby="titulo-recomendacoes">
    <h2 id="titulo-recomendacoes">Recomendações</h2>
    <p v-if="carregando" class="estado" role="status">Carregando recomendações...</p>
    <p v-else-if="erro" class="estado erro" role="alert">{{ erro }}</p>
    <p v-else-if="!recomendacoes.length" class="estado">Nada a recomendar por enquanto.</p>
    <ul v-else class="lista">
      <li v-for="(recomendacao, indice) in recomendacoes" :key="indice" class="item">
        <span>{{ recomendacao.texto }}</span>
        <button
          v-if="recomendacao.acao !== 'NENHUMA'"
          type="button"
          class="botao-acao"
          @click="agir(recomendacao)"
        >
          {{ rotuloDoBotao(recomendacao) }}
        </button>
      </li>
    </ul>
  </section>
</template>

<style scoped>
.recomendacoes {
  display: grid;
  gap: 8px;
  padding: 14px 16px;
  border: 1px solid #dbeafe;
  border-radius: 10px;
  background: #eff6ff;
}

h2 {
  margin: 0;
  color: #1e3a8a;
  font-size: 15px;
}

.estado {
  margin: 0;
  color: #475569;
  font-size: 13px;
}

.estado.erro {
  color: #b91c1c;
}

.lista {
  display: grid;
  gap: 8px;
  margin: 0;
  padding: 0;
  list-style: none;
}

.item {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  color: #1e293b;
  font-size: 14px;
}

.botao-acao {
  padding: 5px 12px;
  border: 1px solid #2563eb;
  border-radius: 6px;
  background: #fff;
  color: #2563eb;
  font: inherit;
  font-size: 13px;
  font-weight: 600;
  cursor: pointer;
}

.botao-acao:hover {
  background: #2563eb;
  color: #fff;
}
</style>
