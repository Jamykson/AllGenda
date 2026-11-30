package com.allgenda.framework.service.impl;

import com.allgenda.framework.exception.EncontroNaoEncontradoException;
import com.allgenda.framework.exception.GrupoNaoEncontradoException;
import com.allgenda.framework.exception.RequisicaoInvalidaException;
import com.allgenda.framework.acesso.AcessoAoGrupo;
import com.allgenda.framework.model.Encontro;
import com.allgenda.framework.model.Grupo;
import com.allgenda.framework.repository.EncontroRepository;
import com.allgenda.framework.repository.GrupoRepository;
import com.allgenda.framework.repository.ImagemAnotacaoRepository;
import com.allgenda.framework.repository.ImagemEncontroRepository;
import com.allgenda.framework.service.EncontroService;
import com.allgenda.framework.service.RemocaoArquivos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class EncontroServiceImpl implements EncontroService {

    private static final String SEM_ACESSO = "Somente participantes do grupo têm acesso aos encontros dele.";

    private final EncontroRepository encontroRepository;
    private final GrupoRepository grupoRepository;
    private final AcessoAoGrupo acesso;
    private final ImagemAnotacaoRepository imagemAnotacaoRepository;
    private final ImagemEncontroRepository imagemEncontroRepository;
    private final RemocaoArquivos remocaoArquivos;

    public EncontroServiceImpl(EncontroRepository encontroRepository, GrupoRepository grupoRepository,
                               AcessoAoGrupo acesso, ImagemAnotacaoRepository imagemAnotacaoRepository,
                               ImagemEncontroRepository imagemEncontroRepository, RemocaoArquivos remocaoArquivos) {
        this.encontroRepository = encontroRepository;
        this.grupoRepository = grupoRepository;
        this.acesso = acesso;
        this.imagemAnotacaoRepository = imagemAnotacaoRepository;
        this.imagemEncontroRepository = imagemEncontroRepository;
        this.remocaoArquivos = remocaoArquivos;
    }

    // Fluxo fixo: valida o que é comum, confere o grupo e a permissão e grava o encontro que a aplicação montou.
    @Override
    public Encontro criar(Encontro encontro, UUID grupoId) {
        if (grupoId == null) {
            throw new RequisicaoInvalidaException("O id do grupo é obrigatório.");
        }
        if (encontro.getData() == null) {
            throw new RequisicaoInvalidaException("A data do encontro é obrigatória.");
        }
        if (encontro.getHorario() == null || encontro.getHorario().isBlank()) {
            throw new RequisicaoInvalidaException("O horário do encontro é obrigatório.");
        }
        if (encontro.getTopico() == null || encontro.getTopico().isBlank()) {
            throw new RequisicaoInvalidaException("O tópico do encontro é obrigatório.");
        }
        encontro.validarAplicacao();                                      // 400, o que é só da subclasse

        Grupo grupo = grupoRepository.findById(grupoId)
                .orElseThrow(() -> new GrupoNaoEncontradoException(grupoId));   // 404
        acesso.exigirDono(grupo.getId(), "Você não tem permissão para criar encontros neste grupo."); // 403

        encontro.setGrupo(grupo);
        return encontroRepository.save(encontro);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Encontro> listarPorGrupo(UUID grupoId) {
        if (!grupoRepository.existsById(grupoId)) {                // 404
            throw new GrupoNaoEncontradoException(grupoId);
        }
        acesso.exigirParticipanteAceito(grupoId, SEM_ACESSO);    // 403
        return encontroRepository.findByGrupoId(grupoId);
    }

    @Override
    @Transactional(readOnly = true)
    public Encontro buscarPorId(UUID id) {
        Encontro encontro = buscar(id);                                           // 404
        acesso.exigirParticipanteAceito(encontro.getGrupo().getId(), SEM_ACESSO);  // 403
        return encontro;
    }

    @Override
    @Transactional(readOnly = true)
    public Encontro buscarParaEdicao(UUID id) {
        Encontro encontro = buscar(id);                                           // 404
        acesso.exigirDono(encontro.getGrupo().getId(), "Você não tem permissão para editar o encontro.");  // 403
        return encontro;
    }

    @Override
    @Transactional
    public Encontro atualizar(Encontro encontro) {
        // primeiro as validações que não consultam o banco: o encontro recebido já vem alterado, e uma consulta
        // antes de validar gravaria nele um valor inválido
        if (encontro.getData() == null) {
            throw new RequisicaoInvalidaException("A data do encontro é obrigatória.");
        }
        if (encontro.getHorario() == null || encontro.getHorario().isBlank()) {
            throw new RequisicaoInvalidaException("O horário do encontro não pode ficar em branco.");
        }
        if (encontro.getTopico() == null || encontro.getTopico().isBlank()) {
            throw new RequisicaoInvalidaException("O tópico do encontro não pode ficar em branco.");
        }
        encontro.setHorario(encontro.getHorario().trim());
        encontro.setTopico(encontro.getTopico().trim());
        encontro.validarAplicacao();                                              // 400, o que é só da subclasse

        if (encontro.getId() == null || !encontroRepository.existsById(encontro.getId())) {
            throw new EncontroNaoEncontradoException(encontro.getId());           // 404
        }
        acesso.exigirDono(encontro.getGrupo().getId(), "Você não tem permissão para editar o encontro.");  // 403
        return encontroRepository.save(encontro);
    }

    @Override
    @Transactional
    public void excluir(UUID id) {
        Encontro encontro = buscar(id);                                           // 404
        acesso.exigirDono(encontro.getGrupo().getId(), "Você não tem permissão para excluir o encontro."); // 403, antes de apagar qualquer coisa

        // a cascata encontro -> anotações -> imagens (e encontro -> imagens avulsas) apaga os registros, mas não os
        // arquivos; as chaves são lidas antes e os arquivos só saem do disco depois que a exclusão é confirmada
        List<String> chaves = new ArrayList<>(imagemAnotacaoRepository.findChavesArmazenamentoByEncontroId(id));
        chaves.addAll(imagemEncontroRepository.findChavesArmazenamentoByEncontroId(id));
        encontroRepository.delete(encontro);
        remocaoArquivos.removerAoConfirmar(chaves);
    }

    private Encontro buscar(UUID id) {
        return encontroRepository.findById(id).orElseThrow(() -> new EncontroNaoEncontradoException(id));
    }
}
