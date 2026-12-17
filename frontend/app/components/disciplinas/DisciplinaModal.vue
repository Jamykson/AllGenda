<script setup lang="ts">

import type { Disciplina, Participante } from "~/types/disciplina"

const { aplicacao, termos, g, corPadrao } = useAplicacao()


const props = defineProps<{

disciplina:Disciplina

}>()

const { listarParticipantes } = useDisciplinas()
const { usuario } = useAuth()

const participantes = ref<Participante[]>([])
const erroParticipantes = ref("")

// só o dono edita os dados da disciplina e remove participantes
const ehDono = computed(() =>
	participantes.value.some(p => p.papel === "DONO" && p.usuarioId === usuario.value?.id)
)

onMounted(async () => {
	try {
		participantes.value = await listarParticipantes(props.disciplina.id)
	}
	catch (err) {
		console.error("[participantes] falha ao listar:", err)
		erroParticipantes.value = mensagemDeErro(err, "Não foi possível carregar os participantes.")
	}
})

function aoRemover(usuarioId: string) {
	participantes.value = participantes.value.filter(p => p.usuarioId !== usuarioId)
}


const emit = defineEmits([

"fechar"

])


</script>



<template>
	<div class="modal-overlay" @click.self="emit('fechar')">
		<section
			class="modal-painel"
			role="dialog"
			aria-modal="true"
			aria-labelledby="titulo-disciplina"
		>
			<header class="modal-header">
				<h2 id="titulo-disciplina">{{ disciplina.nome }}</h2>
				<button
					type="button"
					class="botao-fechar"
					:aria-label="`Fechar detalhes ${g.grupo.da} ${termos.grupo}`"
					@click="emit('fechar')"
				>
					×
				</button>
			</header>

			<dl v-if="aplicacao.camposDoGrupo.some(campo => disciplina[campo.chave])" class="dados-disciplina" :aria-label="`Dados ${g.grupo.da} ${termos.grupo}`">
			  <template v-for="campo in aplicacao.camposDoGrupo" :key="campo.chave"><div v-if="rotuloDoValor(campo, disciplina[campo.chave])"><dt>{{ campo.rotulo }}</dt><dd>{{ rotuloDoValor(campo, disciplina[campo.chave]) }}</dd></div></template>
			</dl>
			<p v-if="disciplina.descricao" class="descricao-disciplina">{{ disciplina.descricao }}</p>
			<EditarDadosDisciplina v-if="ehDono" :disciplina="disciplina" />

			<div class="personalizacao-area">
				<h3>Personalização</h3>
				<div class="personalizacao-toolbar" :aria-label="`Personalizar ${termos.grupo}`">
					<EditarNome :disciplina="disciplina" />
					<EditarCor :disciplina="disciplina" />
					<EditarIcone :disciplina="disciplina" />
				</div>
			</div>

			<ParticipantesDisciplina
				:disciplina-id="disciplina.id"
				:participantes="participantes"
				:eh-dono="ehDono"
				:erro="erroParticipantes"
				@removido="aoRemover"
			/>

						<ListaAulasDisciplina :disciplina-id="disciplina.id" :cor="(disciplina.cor as string) || corPadrao" />
			<HorarioModal :disciplina="disciplina" :pode-editar="ehDono" />
		</section>
	</div>
</template>

<style scoped>
.modal-overlay {
	position: fixed;
	inset: 0;
	z-index: 60;
	display: flex;
	align-items: center;
	justify-content: center;
	box-sizing: border-box;
	overflow-y: auto;
	padding: 16px;
	background: rgb(15 23 42 / 40%);
}

.modal-painel {
	width: min(700px, 100%);
	max-height: calc(100dvh - 32px);
	box-sizing: border-box;
	overflow-y: auto;
	padding: 20px;
	border: 1px solid #e2e8f0;
	border-radius: 12px;
	background: #fff;
	box-shadow: 0 14px 40px rgb(15 23 42 / 14%);
}

.modal-header {
	display: flex;
	align-items: center;
	justify-content: space-between;
	gap: 16px;
}

.modal-header h2 {
	min-width: 0;
	overflow-wrap: anywhere;
	color: #0f172a;
	font-size: 18px;
	font-weight: 700;
}

.descricao-disciplina {
	margin: 8px 0 0;
	color: #64748b;
	font-size: 14px;
	line-height: 1.5;
	overflow-wrap: anywhere;
	white-space: pre-line;
}

.botao-fechar {
	display: grid;
	width: 32px;
	height: 32px;
	flex: 0 0 32px;
	place-items: center;
	border: 0;
	border-radius: 5px;
	background: transparent;
	color: #64748b;
	font-size: 22px;
	cursor: pointer;
}

.botao-fechar:hover {
	background: #f1f5f9;
	color: #0f172a;
}

.botao-fechar:focus-visible {
	outline: 2px solid #2563eb;
	outline-offset: 2px;
}

.personalizacao-toolbar {
	display: flex;
	align-items: center;
	gap: 8px;
	margin-top: 14px;
}

.personalizacao-area h3 {
	color: #334155;
	font-size: 13px;
	font-weight: 600;
}

@media (max-width: 520px) {
	.modal-overlay {
		align-items: flex-start;
		padding: 10px;
	}

	.modal-painel {
		max-height: calc(100dvh - 20px);
		padding: 18px;
	}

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