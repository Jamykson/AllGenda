package com.allgenda.framework.acesso;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.allgenda.framework.exception.AcessoNegadoException;
import com.allgenda.framework.model.PapelParticipacao;
import com.allgenda.framework.model.Participacao;
import com.allgenda.framework.model.StatusParticipacao;
import com.allgenda.framework.repository.ParticipacaoRepository;
import com.allgenda.framework.service.UsuarioAutenticado;

// Responde "a pessoa logada pode fazer isto neste grupo?". As regras são fixas e são só duas: participante
// aceito (ver, anotar, usar o assistente) e dono (todo o resto). Quem chama pode passar a própria mensagem,
// para o 403 continuar dizendo o que a pessoa tentou fazer.
@Component
public class AcessoAoGrupo {

    private static final String SEM_ACESSO = "Somente participantes do grupo têm acesso a ele.";
    private static final String SEM_PERMISSAO = "Você não tem permissão para fazer isso neste grupo.";

    private final ParticipacaoRepository participacaoRepository;
    private final UsuarioAutenticado usuarioAutenticado;

    public AcessoAoGrupo(ParticipacaoRepository participacaoRepository, UsuarioAutenticado usuarioAutenticado) {
        this.participacaoRepository = participacaoRepository;
        this.usuarioAutenticado = usuarioAutenticado;
    }

    public void exigirParticipanteAceito(UUID grupoId) {
        exigirParticipanteAceito(grupoId, SEM_ACESSO);
    }

    // sem participação, pendente ou recusada: sem acesso (403)
    public void exigirParticipanteAceito(UUID grupoId, String mensagem) {
        participacaoAceita(grupoId, mensagem);
    }

    public void exigirDono(UUID grupoId) {
        exigirDono(grupoId, SEM_PERMISSAO);
    }

    // precisa ser participante aceito e ter o papel de dono (403)
    public void exigirDono(UUID grupoId, String mensagem) {
        Participacao participacao = participacaoAceita(grupoId, mensagem);
        if (participacao.getPapel() != PapelParticipacao.DONO) {
            throw new AcessoNegadoException(mensagem);
        }
    }

    // o id da pessoa logada (401 se não houver autenticação)
    public UUID usuarioId() {
        return usuarioAutenticado.id();
    }

    // Sem lançar erro: a pessoa logada é dona do grupo (participação aceita com o papel de dono)?
    public boolean ehDono(UUID grupoId) {
        return participacaoRepository.findByUsuarioIdAndGrupoId(usuarioAutenticado.id(), grupoId)
                .filter(participacao -> participacao.getStatus() == StatusParticipacao.ACEITO)
                .filter(participacao -> participacao.getPapel() == PapelParticipacao.DONO)
                .isPresent();
    }

    private Participacao participacaoAceita(UUID grupoId, String mensagem) {
        return participacaoRepository.findByUsuarioIdAndGrupoId(usuarioAutenticado.id(), grupoId)
                .filter(participacao -> participacao.getStatus() == StatusParticipacao.ACEITO)
                .orElseThrow(() -> new AcessoNegadoException(mensagem));
    }
}
