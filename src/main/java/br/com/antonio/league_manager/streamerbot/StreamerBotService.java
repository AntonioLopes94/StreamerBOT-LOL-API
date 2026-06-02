package br.com.antonio.league_manager.streamerbot;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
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
    private volatile boolean defaultActionsLoaded = false;

    public StreamerBotService(StreamerBotApiClient streamerBotApiClient,
                              @Qualifier("streamerBotTaskScheduler") TaskScheduler streamerBotTaskScheduler) {
        this.streamerBotApiClient = streamerBotApiClient;
        this.streamerBotTaskScheduler = streamerBotTaskScheduler;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void startDefaultActionsLoader() {
        scheduleLoadDefaultActions(Duration.ZERO);
    }

    private void scheduleLoadDefaultActions(Duration delay) {
        streamerBotTaskScheduler.schedule(
                this::loadDefaultActions,
                Instant.now().plus(delay)
        );
    }

    public void loadDefaultActions(){
        if (defaultActionsLoaded) {
            return;
        }
        println("Carregando o defaultActions");
        try {
            println("Try no defaultActions");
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
            println("Error while loading default actions: " + e.getClass().getSimpleName());
            println("Message: " + e.getMessage());
            println("Tentando carregar defaultActions novamente em " + nextRetryDelay.toSeconds() + " segundos");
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
            println("Action ainda nao carregada: " + defaultAction);
            return;
        }
        streamerBotApiClient.postDoAction(action);
    }
}
