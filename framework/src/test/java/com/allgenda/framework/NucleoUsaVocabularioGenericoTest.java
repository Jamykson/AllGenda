package com.allgenda.framework;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

// Regra do framework: o núcleo fala em grupo, encontro e evento. Disciplina e aula são palavras do AllGenda,
// então não podem aparecer nas rotas, nos campos do JSON nem nos nomes do núcleo (os comentários podem citar
// o AllGenda como exemplo, e por isso só os termos de código abaixo são proibidos).
// Que o núcleo não conhece nenhuma aplicação já não precisa de teste: ele é um módulo Maven que não depende
// de nenhum outro, então um import de com.allgenda.aplicacao nem compilaria.
class NucleoUsaVocabularioGenericoTest {

    private static final Path NUCLEO = Path.of("src/main/java/com/allgenda/framework");

    private static final List<String> TERMOS_DO_ALLGENDA = List.of(
            "/api/disciplinas", "/api/aulas", "/disciplinas/", "/aulas/",
            "disciplinaId", "disciplinaNome", "aulaId", "aulaData", "aulaTopico", "ImagemAula");

    @Test
    void nenhumArquivoDoNucleoUsaTermosDoAllGenda() throws IOException {
        assertThat(NUCLEO).isDirectory();
        try (Stream<Path> arquivos = Files.walk(NUCLEO)) {
            List<String> violacoes = arquivos.filter(arquivo -> arquivo.toString().endsWith(".java"))
                    .flatMap(NucleoUsaVocabularioGenericoTest::termosProibidosEm)
                    .toList();
            assertThat(violacoes).as("termos do AllGenda dentro do núcleo").isEmpty();
        }
    }

    private static Stream<String> termosProibidosEm(Path arquivo) {
        try {
            String texto = Files.readString(arquivo);
            return TERMOS_DO_ALLGENDA.stream().filter(texto::contains).map(termo -> arquivo.getFileName() + ": " + termo);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
