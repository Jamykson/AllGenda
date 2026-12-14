package com.allgenda;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// A aplicação RPGenda. Fica no pacote com.allgenda, como a AllgendaApplication, para varrer o núcleo (módulo
// framework) e o pacote da aplicação (com.allgenda.aplicacao.rpgenda) sem configuração extra.
@SpringBootApplication
public class RpgendaApplication {

	public static void main(String[] args) {
		SpringApplication.run(RpgendaApplication.class, args);
	}

}
