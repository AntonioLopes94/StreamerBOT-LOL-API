package br.com.antonio.league_manger.LeagueOfLegends.Client;

import br.com.antonio.league_manger.Config.LogConfig;
import br.com.antonio.league_manger.LeagueOfLegends.CurrentPlayer.CurrentPlayerService;
import br.com.antonio.league_manger.LeagueOfLegends.InGame.InGameService;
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
    private final InGameService inGameService;
    private final CurrentPlayerService currentPlayerService;
    private final ChampSelectService champSelectService;
    private final ReadyCheckService readyCheckService;
    private final RefreshScope refreshScope;
    private final LogConfig logConfig;

    public LeagueClientService(InGameService inGameService,
                               @Qualifier("leagueClientApi") RestClient leagueClientApi,
                               ReadyCheckService readyCheckService,
                               RefreshScope refreshScope,
                               CurrentPlayerService currentPlayerService,
                               ChampSelectService champSelectService, LogConfig logConfig) {
        this.inGameService = inGameService;
        this.leagueClientApi = leagueClientApi;
        this.readyCheckService = readyCheckService;
        this.refreshScope = refreshScope;
        this.currentPlayerService = currentPlayerService;
        this.champSelectService = champSelectService;
        this.logConfig = logConfig;
    }

    @Scheduled(fixedDelay = 5000)
    public void clientHandler(){
        try {
            String actualGameFlowPhase = gameFlowPhase();
            logConfig.logFilter("GameFlowPhase atual: [" + actualGameFlowPhase + "]");
//            println("GameFlowPhase atual: [" + actualGameFlowPhase + "]");
            switch (actualGameFlowPhase){
                case GameFlowPhase.NONE ->
                    currentPlayerService.updateCurrentPlayerInfos();
                case GameFlowPhase.LOBBY, GameFlowPhase.MATCHMAKING ->
                    inGameService.postGameVariablesReset();
                case GameFlowPhase.READY_CHECK ->
                        readyCheckService.acceptReadyCheck();
                case GameFlowPhase.CHAMP_SELECT -> {
                    try {
                        ChampSelectSession champSelectSession = champSelectService.getChampSelectSession();
                        Integer actionId = champSelectService.findMyBanActionId(champSelectSession);
                        if (actionId != null) {
                            champSelectService.hoverBan(actionId, 33);
                            champSelectService.completeAction(actionId);
                            println("Complete sent for actionId: " + actionId);
                        }
                    } catch (NullPointerException _) {
                        println("Null no try do hover");
                    }
                }
                case GameFlowPhase.GAME_START ->
                    println("Partida começando");
                case GameFlowPhase.IN_PROGRESS -> {
                    inGameService.InGameEventListener();
                    inGameService.eventHandler(inGameService.getLastEvent());
                }
                default ->
                    println("default handler do client");
            }
        } catch (ResourceAccessException | HttpClientErrorException _) {
            println("Jogo nao esta aberto");
            refreshScope.refresh("leagueClientApi");
        }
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