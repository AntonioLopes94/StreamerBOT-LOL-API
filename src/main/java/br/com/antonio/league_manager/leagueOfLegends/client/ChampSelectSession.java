package br.com.antonio.league_manager.leagueOfLegends.client;

import java.util.List;

public record ChampSelectSession(
        int localPlayerCellId,
        List<List<ChampSelectAction>> actions
) {
}
