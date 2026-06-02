package br.com.antonio.league_manager.config;

import org.springframework.stereotype.Component;

import static java.lang.IO.println;
@Component
public class LogConfig {
    private String lastMessage = "";
    public void logDuplicatorFilter(String mensagem){
        if (mensagem == null || mensagem.isBlank()) {
            return;
        }

        if(!mensagem.equals(lastMessage)){
            println(mensagem);
            lastMessage = mensagem;
        }
    }
}
