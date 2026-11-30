package com.allgenda.framework.service.impl;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.allgenda.framework.acesso.AcessoAoGrupo;
import com.allgenda.framework.exception.RequisicaoInvalidaException;
import com.allgenda.framework.model.Encontro;
import com.allgenda.framework.model.Evento;
import com.allgenda.framework.model.Grupo;
import com.allgenda.framework.repository.EncontroRepository;
import com.allgenda.framework.repository.EventoRepository;
import com.allgenda.framework.repository.GrupoRepository;
import com.allgenda.framework.repository.ImagemAnotacaoRepository;
import com.allgenda.framework.repository.ImagemEncontroRepository;
import com.allgenda.framework.repository.ParticipacaoRepository;
import com.allgenda.framework.repository.RecorrenciaRepository;
import com.allgenda.framework.service.ArmazenamentoService;
import com.allgenda.framework.service.RemocaoArquivos;
import com.allgenda.framework.service.UsuarioAutenticado;

// O núcleo chama validarAplicacao() ao criar grupo, encontro e evento, e nada é gravado se a subclasse rejeitar.
class ValidacaoDaAplicacaoTest {

    static class GrupoQueRejeita extends Grupo {
        @Override
        public void validarAplicacao() {
            throw new RequisicaoInvalidaException("grupo inválido para a aplicação");
        }
    }

    static class EncontroQueRejeita extends Encontro {
        @Override
        public void validarAplicacao() {
            throw new RequisicaoInvalidaException("encontro inválido para a aplicação");
        }
    }

    static class EventoQueRejeita extends Evento {
        @Override
        public void validarAplicacao() {
            throw new RequisicaoInvalidaException("evento inválido para a aplicação");
        }
    }

    private GrupoRepository grupos;
    private AcessoAoGrupo acesso;
    private EncontroRepository encontros;
    private EventoRepository eventos;

    @BeforeEach
    void setUp() {
        grupos = mock(GrupoRepository.class);
        acesso = mock(AcessoAoGrupo.class);
        encontros = mock(EncontroRepository.class);
        eventos = mock(EventoRepository.class);
    }

    @Test
    void grupoRejeitadoPelaSubclasseNaoEGravado() {
        ParticipacaoRepository participacoes = mock(ParticipacaoRepository.class);
        GrupoServiceImpl service = new GrupoServiceImpl(grupos, participacoes, mock(RecorrenciaRepository.class),
                mock(ImagemAnotacaoRepository.class), mock(ImagemEncontroRepository.class),
                new RemocaoArquivos(mock(ArmazenamentoService.class)), mock(UsuarioAutenticado.class), acesso);
        Grupo grupo = new GrupoQueRejeita();
        grupo.setNome("Qualquer");

        assertThatThrownBy(() -> service.criar(grupo))
                .isInstanceOf(RequisicaoInvalidaException.class).hasMessage("grupo inválido para a aplicação");

        verify(grupos, never()).save(any());
        verify(participacoes, never()).save(any());
    }

    @Test
    void encontroRejeitadoPelaSubclasseNaoEGravado() {
        EncontroServiceImpl service = new EncontroServiceImpl(encontros, grupos, acesso,
                mock(ImagemAnotacaoRepository.class), mock(ImagemEncontroRepository.class),
                new RemocaoArquivos(mock(ArmazenamentoService.class)));
        Encontro encontro = new EncontroQueRejeita();
        encontro.setData(LocalDate.of(2026, 12, 1));
        encontro.setHorario("08:00");
        encontro.setTopico("Tema");

        assertThatThrownBy(() -> service.criar(encontro, UUID.randomUUID()))
                .isInstanceOf(RequisicaoInvalidaException.class).hasMessage("encontro inválido para a aplicação");

        verify(encontros, never()).save(any());
    }

    @Test
    void eventoRejeitadoPelaSubclasseNaoEGravado() {
        EventoServiceImpl service = new EventoServiceImpl(eventos, grupos, acesso);
        Evento evento = new EventoQueRejeita();
        evento.setDescricao("Prova 1");
        evento.setData(LocalDate.of(2026, 12, 1));

        assertThatThrownBy(() -> service.criar(evento, UUID.randomUUID()))
                .isInstanceOf(RequisicaoInvalidaException.class).hasMessage("evento inválido para a aplicação");

        verify(eventos, never()).save(any());
    }
}
