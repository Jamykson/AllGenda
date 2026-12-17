<script setup lang="ts">
import type { Disciplina } from '~/types/disciplina'

const props = defineProps<{
  disciplina: Disciplina
}>()

const { atualizar } = useDisciplinas()
const { aplicacao, termos, g } = useAplicacao()
const campos = aplicacao.camposDoGrupo

const editando = ref(false)
const descricao = ref('')
// os campos exclusivos da aplicação (código, professor e semestre no AllGenda), um valor de texto por campo
const valores = ref<ValoresDosCampos>({})
const salvando = ref(false)
const erro = ref('')

function comecar() {
  descricao.value = props.disciplina.descricao ?? ''
  valores.value = valoresDosCampos(campos, props.disciplina)
  erro.value = ''
  editando.value = true
}

async function salvar() {
  if (faltaCampoObrigatorio(campos, valores.value)) {
    erro.value = `Informe ${frasePedindoCampos(campos)} ${g.grupo.da} ${termos.grupo}.`
    return
  }
  const erroNumero = campos.map(campo => campo.tipo === 'numero' ? erroDoCampoNumerico(campo, valores.value[campo.chave] ?? '') : '').find(Boolean)
  if (erroNumero) {
    erro.value = erroNumero
    return
  }
  salvando.value = true
  erro.value = ''
  try {
    const atualizada = await atualizar(props.disciplina.id, {
      descricao: descricao.value,
      campos: valores.value
    })
    // muda o mesmo objeto da lista, assim o card também mostra os novos dados
    props.disciplina.descricao = atualizada.descricao ?? null
    for (const campo of campos) {
      props.disciplina[campo.chave] = atualizada[campo.chave]
    }
    props.disciplina.rotulo = atualizada.rotulo
    editando.value = false
  }
  catch (err) {
    console.error('[disciplina] falha ao salvar os dados:', err)
    erro.value = mensagemDeErro(err, `Não foi possível salvar os dados ${g.grupo.da} ${termos.grupo}.`)
  }
  finally {
    salvando.value = false
  }
}
</script>

<template>
  <div class="editar-descricao">
    <button v-if="!editando" type="button" class="link-acao" @click="comecar">
      Editar dados {{ g.grupo.da }} {{ termos.grupo }}
    </button>

    <form v-else class="edicao-descricao" @submit.prevent="salvar">
      <template v-for="campo in campos" :key="campo.chave">
        <label class="rotulo" :for="`${campo.chave}-disciplina-edicao`">{{ campo.rotulo }}</label>
        <select
          v-if="campo.tipo === 'selecao'"
          :id="`${campo.chave}-disciplina-edicao`"
          v-model="valores[campo.chave]"
          :required="campo.obrigatorio"
          :disabled="salvando"
        >
          <option value="" :disabled="campo.obrigatorio">{{ campo.obrigatorio ? 'Selecione' : 'Não informar' }}</option>
          <option v-for="opcao in campo.opcoes" :key="opcao.valor" :value="opcao.valor">{{ opcao.rotulo }}</option>
        </select>
        <input
          v-else
          :id="`${campo.chave}-disciplina-edicao`"
          v-model="valores[campo.chave]"
          type="text"
          :inputmode="campo.tipo === 'numero' ? 'numeric' : undefined"
          :maxlength="campo.maximo"
          :placeholder="campo.placeholder"
          :required="campo.obrigatorio"
          :disabled="salvando"
        >
      </template>
      <label class="rotulo" for="descricao-disciplina">Descrição (opcional)</label>
      <textarea
        id="descricao-disciplina"
        v-model="descricao"
        rows="3"
        maxlength="500"
        :disabled="salvando"
      />
      <p v-if="erro" class="erro" role="alert">{{ erro }}</p>
      <div class="acoes">
        <button type="submit" class="botao-primario" :disabled="salvando">
          {{ salvando ? 'Salvando...' : 'Salvar' }}
        </button>
        <button type="button" class="botao-secundario" :disabled="salvando" @click="editando = false">
          Cancelar
        </button>
      </div>
    </form>
  </div>
</template>

<style scoped>
.editar-descricao {
  margin-top: 6px;
}

.link-acao {
  padding: 0;
  border: 0;
  background: transparent;
  color: #2563eb;
  font: inherit;
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
}

.link-acao:hover {
  text-decoration: underline;
}

.edicao-descricao {
  display: grid;
  gap: 8px;
}

.rotulo {
  color: #334155;
  font-size: 13px;
  font-weight: 600;
}

input,
select,
textarea {
  box-sizing: border-box;
  width: 100%;
  padding: 8px;
  border: 1px solid #cbd5e1;
  border-radius: 6px;
  font: inherit;
  resize: vertical;
}

.erro {
  margin: 0;
  color: #b91c1c;
  font-size: 13px;
}

.acoes {
  display: flex;
  gap: 8px;
}

.botao-primario,
.botao-secundario {
  padding: 6px 14px;
  border: 1px solid #cbd5e1;
  border-radius: 6px;
  background: #fff;
  color: #334155;
  font: inherit;
  font-weight: 600;
  cursor: pointer;
}

.botao-primario {
  border-color: #2563eb;
  background: #2563eb;
  color: #fff;
}
</style>
