package br.com.antonio.league_manager.leagueOfLegends.client;

import br.com.antonio.league_manager.config.LogConfig;
import br.com.antonio.league_manager.leagueOfLegends.currentPlayer.CurrentPlayerService;
import br.com.antonio.league_manager.leagueOfLegends.inGame.InGameService;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cloud.context.scope.refresh.RefreshScope;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import static java.lang.IO.println;

@Service
public class LeagueClientService{
    private final RestClient leagueClientApi;
    public LeagueClientService(@Qualifier("leagueClientApi") RestClient leagueClientApi) {
        this.leagueClientApi = leagueClientApi;
    }

    public String gameFlowPhase() {
        return leagueClientApi
                .get()
                .uri("/lol-gameflow/v1/gameflow-phase")
                .retrieve()
                .body(String.class)
                .replace("\"", "");
    }
}