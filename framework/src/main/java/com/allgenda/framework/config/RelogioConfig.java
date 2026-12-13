package com.allgenda.framework.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// O relógio do sistema como um objeto injetável: quem precisa saber "que dia é hoje" (as recomendações) o recebe
// por aqui, e os testes entregam um relógio fixo no lugar.
@Configuration
public class RelogioConfig {

    @Bean
    public Clock relogio() {
        return Clock.systemDefaultZone();
    }
}
