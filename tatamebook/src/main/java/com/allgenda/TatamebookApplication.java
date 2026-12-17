package com.allgenda;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// A aplicação TatameBook. Fica no pacote com.allgenda, como a AllgendaApplication e a RpgendaApplication, para
// varrer o núcleo (módulo framework) e o pacote da aplicação (com.allgenda.aplicacao.tatamebook) sem configuração extra.
@SpringBootApplication
public class TatamebookApplication {

	public static void main(String[] args) {
		SpringApplication.run(TatamebookApplication.class, args);
	}

}
