import { escolherAplicacao } from './app/config/aplicacoes'

// A aplicação exibida (AllGenda, RPGenda...) vem de NUXT_PUBLIC_APLICACAO; o padrão é o AllGenda.
// Tudo o que muda de uma aplicação para outra está em app/config/aplicacoes/<aplicacao>.ts.
const aplicacao = escolherAplicacao(process.env.NUXT_PUBLIC_APLICACAO)

const apiBase = process.env.NUXT_PUBLIC_API_BASE
  || (
    process.env.CODESPACE_NAME && process.env.GITHUB_CODESPACES_PORT_FORWARDING_DOMAIN
      ? `https://${process.env.CODESPACE_NAME}-${aplicacao.portas.api}.${process.env.GITHUB_CODESPACES_PORT_FORWARDING_DOMAIN}`
      : `http://localhost:${aplicacao.portas.api}`
  )

export default defineNuxtConfig({
  compatibilityDate: '2025-07-15',

  future: {
    compatibilityVersion: 4
  },

  devtools: { enabled: false },

  devServer: {
    host: '0.0.0.0',
    port: aplicacao.portas.front
  },

  app: {
    head: {
      title: aplicacao.nome
    }
  },

  modules: ['@nuxtjs/tailwindcss'],

  components: [
    {
      path: '~/components',
      pathPrefix: false
    }
  ],

  runtimeConfig: {
    public: {
      apiBase,
      aplicacao: aplicacao.id,
      // credenciais do usuário de teste usado nas chamadas à API; vazias = desligado (sempre vazias fora do `nuxt dev`)
      usuarioDeTesteNaApi: {
        email: '',
        senha: ''
      }
    }
  },

  // só no `nuxt dev`: as credenciais do usuário de teste nunca entram no build de produção
  $development: {
    runtimeConfig: {
      public: {
        usuarioDeTesteNaApi: process.env.API_COM_USUARIO_DE_TESTE === 'true'
          ? {
              email: process.env.DEV_USUARIO_EMAIL ?? '',
              senha: process.env.DEV_USUARIO_SENHA ?? ''
            }
          : { email: '', senha: '' }
      }
    }
  }
})