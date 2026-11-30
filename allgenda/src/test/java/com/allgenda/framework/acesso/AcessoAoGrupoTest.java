package com.allgenda.framework.acesso;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.allgenda.framework.exception.AcessoNegadoException;
import com.allgenda.framework.model.PapelParticipacao;
import com.allgenda.framework.model.StatusParticipacao;
import com.allgenda.framework.repository.ParticipacaoRepository;
import com.allgenda.framework.service.UsuarioAutenticado;

// As duas regras fixas de acesso: participante aceito e dono.
class AcessoAoGrupoTest {

    private final UUID usuarioId = UUID.randomUUID();
    private final UUID grupoId = UUID.randomUUID();
    private ParticipacaoRepository participacoes;
    private AcessoAoGrupo acesso;

    @BeforeEach
    void setUp() {
        participacoes = mock(ParticipacaoRepository.class);
        UsuarioAutenticado autenticado = mock(UsuarioAutenticado.class);
        when(autenticado.id()).thenReturn(usuarioId);
        acesso = new AcessoAoGrupo(participacoes, autenticado);
    }

    private void participa(PapelParticipacao papel, StatusParticipacao status) {
        when(participacoes.findByUsuarioIdAndGrupoId(usuarioId, grupoId))
                .thenReturn(Optional.of(ParticipacaoDeTeste.participacao(papel, status)));
    }

    @Test
    void participanteAceitoPassa() {
        participa(PapelParticipacao.MEMBRO, StatusParticipacao.ACEITO);
        assertThatCode(() -> acesso.exigirParticipanteAceito(grupoId)).doesNotThrowAnyException();
    }

    @Test
    void quemNaoParticipaRecebeAcessoNegadoComAMensagemPedida() {
        when(participacoes.findByUsuarioIdAndGrupoId(usuarioId, grupoId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> acesso.exigirParticipanteAceito(grupoId, "sem acesso"))
                .isInstanceOf(AcessoNegadoException.class).hasMessage("sem acesso");
    }

    @Test
    void convitePendenteNaoDaAcesso() {
        participa(PapelParticipacao.MEMBRO, StatusParticipacao.PENDENTE);
        assertThatThrownBy(() -> acesso.exigirParticipanteAceito(grupoId)).isInstanceOf(AcessoNegadoException.class);
    }

    @Test
    void donoAceitoPassaNoQueExigeODono() {
        participa(PapelParticipacao.DONO, StatusParticipacao.ACEITO);
        assertThatCode(() -> acesso.exigirDono(grupoId)).doesNotThrowAnyException();
    }

    @Test
    void membroNaoPassaNoQueExigeODonoEOuveAMensagemPedida() {
        participa(PapelParticipacao.MEMBRO, StatusParticipacao.ACEITO);
        assertThatThrownBy(() -> acesso.exigirDono(grupoId, "só o dono"))
                .isInstanceOf(AcessoNegadoException.class).hasMessage("só o dono");
    }

    @Test
    void donoComConvitePendenteNaoPassa() {
        participa(PapelParticipacao.DONO, StatusParticipacao.PENDENTE);
        assertThatThrownBy(() -> acesso.exigirDono(grupoId)).isInstanceOf(AcessoNegadoException.class);
    }

    @Test
    void semParticipacaoNaoPassaNoQueExigeODono() {
        when(participacoes.findByUsuarioIdAndGrupoId(usuarioId, grupoId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> acesso.exigirDono(grupoId)).isInstanceOf(AcessoNegadoException.class);
    }

    @Test
    void ehDonoSoEVerdadeParaODonoAceitoESemLancarErro() {
        participa(PapelParticipacao.DONO, StatusParticipacao.ACEITO);
        org.assertj.core.api.Assertions.assertThat(acesso.ehDono(grupoId)).isTrue();
        participa(PapelParticipacao.MEMBRO, StatusParticipacao.ACEITO);
        org.assertj.core.api.Assertions.assertThat(acesso.ehDono(grupoId)).isFalse();
        participa(PapelParticipacao.DONO, StatusParticipacao.PENDENTE);
        org.assertj.core.api.Assertions.assertThat(acesso.ehDono(grupoId)).isFalse();
        when(participacoes.findByUsuarioIdAndGrupoId(usuarioId, grupoId)).thenReturn(Optional.empty());
        org.assertj.core.api.Assertions.assertThat(acesso.ehDono(grupoId)).isFalse();
    }
}
