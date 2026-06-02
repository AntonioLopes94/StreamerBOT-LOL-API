package br.com.antonio.league_manager.leagueOfLegends.client;

import br.com.antonio.league_manager.config.LogConfig;
import br.com.antonio.league_manager.leagueOfLegends.currentPlayer.CurrentPlayerService;
import br.com.antonio.league_manager.leagueOfLegends.inGame.InGameService;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.cloud.context.scope.refresh.RefreshScope;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;

import java.time.Duration;
import java.time.Instant;

@Service
public class GameFlowHandler {
    private final InGameService inGameService;
    private final CurrentPlayerService currentPlayerService;
    private final ChampSelectService champSelectService;
    private final ReadyCheckService readyCheckService;
    private final RefreshScope refreshScope;
    private final LogConfig logConfig;
    private final LeagueClientService leagueClientService;
    private final TaskScheduler taskScheduler;

    public GameFlowHandler(InGameService inGameService,
                           CurrentPlayerService currentPlayerService,
                           ChampSelectService champSelectService,
                           ReadyCheckService readyCheckService,
                           RefreshScope refreshScope,
                           LogConfig logConfig, LeagueClientService leagueClientService,
                           @Qualifier("gameFlowTaskScheduler") TaskScheduler taskScheduler) {
        this.inGameService = inGameService;
        this.currentPlayerService = currentPlayerService;
        this.champSelectService = champSelectService;
        this.readyCheckService = readyCheckService;
        this.refreshScope = refreshScope;
        this.logConfig = logConfig;
        this.leagueClientService = leagueClientService;
        this.taskScheduler = taskScheduler;
    }

    @PostConstruct
    public void startClientHandler(){
        scheduleNextRun(Duration.ZERO);
    }

    public void scheduleNextRun(Duration duration){
        taskScheduler.schedule(
                this::clientHandler,
                Instant.now().plus(duration)
        );
    }

    public void clientHandler(){
        Duration nextDelay = Duration.ofSeconds(1);
        try {
            String actualGameFlowPhase = leagueClientService.gameFlowPhase();
            logConfig.logDuplicatorFilter("GameFlowPhase atual: [" + actualGameFlowPhase + "]");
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
                            logConfig.logDuplicatorFilter("Complete sent for actionId: " + actionId);
                        }
                    } catch (NullPointerException _) {
                        logConfig.logDuplicatorFilter("Null no try do hover");
                    }
                }
                case GameFlowPhase.GAME_START ->
                        logConfig.logDuplicatorFilter("Partida começando");
                case GameFlowPhase.IN_PROGRESS -> {
                    inGameService.InGameEventListener();
                    inGameService.eventHandler(inGameService.getLastEvent());
                }
                default ->
                        logConfig.logDuplicatorFilter("default handler do client");
            }
        } catch (ResourceAccessException | HttpClientErrorException _) {
            logConfig.logDuplicatorFilter("Jogo nao esta aberto");
            refreshScope.refresh("leagueClientApi");
        }finally{
            scheduleNextRun(nextDelay);
        }
    }
}
