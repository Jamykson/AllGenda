package com.allgenda.framework.mapper;

import com.allgenda.framework.dto.response.ImagemEncontroResponseDTO;
import com.allgenda.framework.model.ImagemEncontro;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class ImagemEncontroMapper {

    public ImagemEncontroResponseDTO toDto(ImagemEncontro imagem) {
        return new ImagemEncontroResponseDTO(
            imagem.getId(),
            imagem.getLegenda(),
            imagem.getNomeOriginal(),
            imagem.getContentType(),
            imagem.getTamanho(),
            "/api/encontros/" + imagem.getEncontro().getId() + "/imagens/" + imagem.getId(),
            imagem.getDataCriacao(),
            imagem.getAutor().getId(),
            imagem.getAutor().getNome(),
            imagem.getEncontro().getId(),
            imagem.getPosicao()
        );
    }

    public List<ImagemEncontroResponseDTO> toDtoList(List<ImagemEncontro> imagens) {
        return imagens.stream().map(this::toDto).toList();
    }
}
