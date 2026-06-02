package br.com.antonio.league_manager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableAsync
public class LeagueManagerApplication {

    public static void main(String[] args)  {
        SpringApplication.run(LeagueManagerApplication.class, args);

    }

}
