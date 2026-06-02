package br.com.antonio.league_manager.streamerbot;

import br.com.antonio.league_manager.config.LogChannel;
import br.com.antonio.league_manager.config.LogConfig;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static java.lang.IO.println;

@Service
public class StreamerBotService {

    private static final Duration INITIAL_RETRY_DELAY = Duration.ofSeconds(5);
    private static final Duration MAX_RETRY_DELAY = Duration.ofMinutes(5);

    private final StreamerBotApiClient streamerBotApiClient;
    private final TaskScheduler streamerBotTaskScheduler;
    private final Map<DefaultActions, Action> defaultActions = new ConcurrentHashMap<>();
    private Duration nextRetryDelay = INITIAL_RETRY_DELAY;
    private final LogConfig logConfig;
    private volatile boolean defaultActionsLoaded = false;

    public StreamerBotService(StreamerBotApiClient streamerBotApiClient,
                              @Qualifier("streamerBotTaskScheduler") TaskScheduler streamerBotTaskScheduler, LogConfig logConfig) {
        this.streamerBotApiClient = streamerBotApiClient;
        this.streamerBotTaskScheduler = streamerBotTaskScheduler;
        this.logConfig = logConfig;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void startDefaultActionsLoader() {
        scheduleLoadDefaultActions(Duration.ZERO);
    }

    private void scheduleLoadDefaultActions(Duration delay) {
        try {
            streamerBotTaskScheduler.schedule(
                    this::loadDefaultActions,
                    Instant.now().plus(delay)
            );
        } catch (TaskRejectedException _) {
            logConfig.logDuplicatorFilter(LogChannel.STREAMERBOT, "StreamerBot scheduler encerrado");
        }
    }

    public void loadDefaultActions(){
        if (defaultActionsLoaded) {
            return;
        }
        logConfig.logDuplicatorFilter(LogChannel.STREAMERBOT, "Carregando o defaultActions");
        try {
            logConfig.logDuplicatorFilter(LogChannel.STREAMERBOT, "Try no defaultActions");
            ActionList actionList = streamerBotApiClient.getActions();
            List<Action> actions = actionList.actions();

            for (Action action : actions) {
                println("Action encontrada: " + action.name() + " | id: " + action.id());
            }
            for  (DefaultActions defaultAction : DefaultActions.values()) {
                actions
                        .stream()
                        .filter(action ->
                                action.name().equals(defaultAction.getActionName()))
                        .findFirst()
                        .ifPresent(foundAction -> {
                            defaultActions.put(defaultAction, foundAction);
                            println("Action assimilada: "
                                    + defaultAction
                                    + " -> "
                                    + foundAction.name()
                                    + " | id: "
                                    + foundAction.id());
                        });
            }
            defaultActionsLoaded = true;
            nextRetryDelay = INITIAL_RETRY_DELAY;
        } catch (Exception e) {
            logConfig.logDuplicatorFilter(LogChannel.STREAMERBOT, "Error while loading default actions: " + e.getClass().getSimpleName());
            logConfig.logDuplicatorFilter(LogChannel.STREAMERBOT, "Message: " + e.getMessage());
            logConfig.logDuplicatorFilter(LogChannel.STREAMERBOT, "Tentando carregar defaultActions novamente em " + nextRetryDelay.toSeconds() + " segundos");
            scheduleLoadDefaultActions(nextRetryDelay);
            nextRetryDelay = nextRetryDelay.multipliedBy(2);
            if (nextRetryDelay.compareTo(MAX_RETRY_DELAY) > 0) {
                nextRetryDelay = MAX_RETRY_DELAY;
            }
        }
    }
//    @Async
    public void doDefaultActions(DefaultActions defaultAction){
        Action action = defaultActions.get(defaultAction);
        if (action == null) {
            logConfig.logDuplicatorFilter(LogChannel.STREAMERBOT, "Action ainda nao carregada: " + defaultAction);
            return;
        }
        streamerBotApiClient.postDoAction(action);
    }
}
