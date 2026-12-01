package com.allgenda.framework.controller;

import com.allgenda.framework.dto.request.ImagemEncontroUpdateDTO;
import com.allgenda.framework.dto.response.ImagemEncontroResponseDTO;
import com.allgenda.framework.mapper.ImagemEncontroMapper;
import com.allgenda.framework.service.ImagemArquivo;
import com.allgenda.framework.service.ImagemEncontroService;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

// Imagens avulsas do encontro, que não pertencem a nenhuma anotação.
@RestController
@RequestMapping("/api/encontros/{encontroId}/imagens")
public class ImagemEncontroController {

    private final ImagemEncontroService service;
    private final ImagemEncontroMapper mapper;

    public ImagemEncontroController(ImagemEncontroService service, ImagemEncontroMapper mapper) {
        this.service = service;
        this.mapper = mapper;
    }

    // o arquivo vai no campo "arquivo" do formulário e a legenda, opcional, no campo "legenda"
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ImagemEncontroResponseDTO> adicionar(@PathVariable UUID encontroId,
                                                           @RequestParam("arquivo") MultipartFile arquivo,
                                                           @RequestParam(value = "legenda", required = false) String legenda) {
        ImagemEncontroResponseDTO criada = mapper.toDto(service.adicionar(encontroId, arquivo, legenda));
        return ResponseEntity.created(URI.create(criada.url())).body(criada);
    }

    @GetMapping
    public List<ImagemEncontroResponseDTO> listar(@PathVariable UUID encontroId) {
        return mapper.toDtoList(service.listarPorEncontro(encontroId));
    }

    // corpo: todos os ids das imagens do encontro, na nova ordem, ex: ["id1", "id2"]
    @PutMapping("/ordem")
    public List<ImagemEncontroResponseDTO> reordenar(@PathVariable UUID encontroId, @RequestBody List<UUID> ids) {
        return mapper.toDtoList(service.reordenar(encontroId, ids));
    }

    @GetMapping("/{imagemId}")
    public ResponseEntity<Resource> baixar(@PathVariable UUID encontroId, @PathVariable UUID imagemId) {
        ImagemArquivo imagem = service.carregar(encontroId, imagemId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(imagem.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(imagem.nome(), StandardCharsets.UTF_8).build().toString())
                .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate())
                .body(imagem.conteudo());
    }

    @PatchMapping("/{imagemId}")
    public ImagemEncontroResponseDTO editarLegenda(@PathVariable UUID encontroId, @PathVariable UUID imagemId,
                                               @RequestBody ImagemEncontroUpdateDTO dto) {
        return mapper.toDto(service.editarLegenda(encontroId, imagemId, dto.legenda()));
    }

    @DeleteMapping("/{imagemId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remover(@PathVariable UUID encontroId, @PathVariable UUID imagemId) {
        service.remover(encontroId, imagemId);
    }
}
