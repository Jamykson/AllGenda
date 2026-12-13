package com.allgenda.framework.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.hibernate.Hibernate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.allgenda.framework.exception.GrupoNaoEncontradoException;
import com.allgenda.framework.exception.RequisicaoInvalidaException;
import com.allgenda.framework.acesso.AcessoAoGrupo;
import com.allgenda.framework.model.Grupo;
import com.allgenda.framework.model.PapelParticipacao;
import com.allgenda.framework.model.Participacao;
import com.allgenda.framework.model.StatusParticipacao;
import com.allgenda.framework.repository.GrupoRepository;
import com.allgenda.framework.repository.ImagemAnotacaoRepository;
import com.allgenda.framework.repository.ImagemEncontroRepository;
import com.allgenda.framework.repository.ParticipacaoRepository;
import com.allgenda.framework.repository.RecorrenciaRepository;
import com.allgenda.framework.service.GrupoService;
import com.allgenda.framework.service.RemocaoArquivos;
import com.allgenda.framework.service.UsuarioAutenticado;

@Service
public class GrupoServiceImpl implements GrupoService {

    private static final int TAMANHO_MAXIMO_DESCRICAO = 500;

    private final GrupoRepository repository;
    private final ParticipacaoRepository participacaoRepository;
    private final RecorrenciaRepository recorrenciaRepository;
    private final ImagemAnotacaoRepository imagemRepository;
    private final ImagemEncontroRepository imagemEncontroRepository;
    private final RemocaoArquivos remocaoArquivos;
    private final UsuarioAutenticado usuarioAutenticado;
    private final AcessoAoGrupo acesso;

    public GrupoServiceImpl(GrupoRepository repository,
                            ParticipacaoRepository participacaoRepository,
                            RecorrenciaRepository recorrenciaRepository,
                            ImagemAnotacaoRepository imagemRepository,
                            ImagemEncontroRepository imagemEncontroRepository,
                            RemocaoArquivos remocaoArquivos,
                            UsuarioAutenticado usuarioAutenticado,
                            AcessoAoGrupo acesso) {
        this.repository = repository;
        this.participacaoRepository = participacaoRepository;
        this.recorrenciaRepository = recorrenciaRepository;
        this.imagemRepository = imagemRepository;
        this.imagemEncontroRepository = imagemEncontroRepository;
        this.remocaoArquivos = remocaoArquivos;
        this.usuarioAutenticado = usuarioAutenticado;
        this.acesso = acesso;
    }

    // Fluxo fixo: valida o que é comum (nome e descrição) e grava o grupo que a aplicação montou, junto com a
    // participação de quem o criou.
    @Override
    @Transactional
    public Grupo criar(Grupo grupo) {
        if (grupo.getNome() == null || grupo.getNome().isBlank()) {
            throw new RequisicaoInvalidaException("O nome do grupo é obrigatório.");
        }
        grupo.setNome(grupo.getNome().trim());
        grupo.setDescricao(normalizarDescricao(grupo.getDescricao()));
        grupo.validarAplicacao();                                         // 400, o que é só da subclasse

        // quem cria o grupo é o dono, com a participação já aceita
        Participacao participacao = new Participacao();
        participacao.setUsuario(usuarioAutenticado.obter());
        participacao.setPapel(PapelParticipacao.DONO);
        participacao.setStatus(StatusParticipacao.ACEITO);
        Grupo salvo = repository.save(grupo);
        salvo.addParticipacao(participacao);
        // A associação não usa cascata: grupo e participação do criador são gravados na mesma transação.
        participacaoRepository.save(participacao);
        return salvo;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Grupo> listarDoUsuario() {
        // só os grupos em que a pessoa participa com status ACEITO (qualquer papel)
        return participacaoRepository
            .findByUsuarioIdAndStatus(usuarioAutenticado.id(), StatusParticipacao.ACEITO)
            .stream()
            .map(Participacao::getGrupo)
            .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Grupo buscarPorId(UUID id) {
        Grupo grupo = repository.findById(id)
            .orElseThrow(() -> new GrupoNaoEncontradoException(id));   // 404
        acesso.exigirParticipanteAceito(id, "Somente participantes do grupo têm acesso a ele."); // 403
        return grupo;
    }

    @Override
    @Transactional(readOnly = true)
    public Grupo buscarParaEdicao(UUID id) {
        Grupo grupo = repository.findById(id)
            .orElseThrow(() -> new GrupoNaoEncontradoException(id));       // 404
        acesso.exigirDono(id, "Você não tem permissão para editar o grupo.");       // 403
        return (Grupo) Hibernate.unproxy(grupo); // o controller testa o tipo da aplicação; um proxy não passaria
    }

    @Override
    @Transactional
    public Grupo atualizar(Grupo grupo) {
        // primeiro as validações que não consultam o banco: o grupo recebido já vem alterado, e uma consulta
        // antes de validar gravaria nele um valor inválido
        if (grupo.getNome() == null || grupo.getNome().isBlank()) {
            throw new RequisicaoInvalidaException("O nome do grupo é obrigatório.");   // 400
        }
        grupo.setNome(grupo.getNome().trim());
        grupo.setDescricao(normalizarDescricao(grupo.getDescricao()));    // 400 se passar do limite
        grupo.validarAplicacao();                                         // 400, o que é só da subclasse

        if (grupo.getId() == null || !repository.existsById(grupo.getId())) {
            throw new GrupoNaoEncontradoException(grupo.getId());          // 404
        }
        acesso.exigirDono(grupo.getId(), "Você não tem permissão para editar o grupo.");       // 403
        return repository.save(grupo);
    }

    @Override
    @Transactional
    public void excluir(UUID id) {
        Grupo grupo = repository.findById(id)
            .orElseThrow(() -> new GrupoNaoEncontradoException(id));   // 404
        acesso.exigirDono(id, "Você não tem permissão para excluir o grupo."); // 403, antes de apagar qualquer coisa

        // a cascata grupo -> encontros -> anotações -> imagens (e encontros -> imagens avulsas) apaga os registros,
        // mas não os arquivos; as chaves são lidas antes e os arquivos só saem do disco depois que a exclusão é confirmada
        List<String> chavesDasImagens = new ArrayList<>(imagemRepository.findChavesArmazenamentoByGrupoId(id));
        chavesDasImagens.addAll(imagemEncontroRepository.findChavesArmazenamentoByGrupoId(id));
        // Remove os vínculos antes do grupo para respeitar as FKs, sem composição JPA.
        participacaoRepository.deleteByGrupoId(id);
        recorrenciaRepository.deleteByGrupoId(id);
        repository.delete(grupo);
        remocaoArquivos.removerAoConfirmar(chavesDasImagens);
    }

    // sem espaços nas pontas; em branco, o grupo fica sem descrição
    private static String normalizarDescricao(String descricao) {
        String semEspacos = descricao == null ? null : descricao.trim();
        if (semEspacos != null && semEspacos.length() > TAMANHO_MAXIMO_DESCRICAO) {
            throw new RequisicaoInvalidaException("A descrição deve ter no máximo " + TAMANHO_MAXIMO_DESCRICAO + " caracteres.");
        }
        return semEspacos == null || semEspacos.isBlank() ? null : semEspacos;
    }
}
