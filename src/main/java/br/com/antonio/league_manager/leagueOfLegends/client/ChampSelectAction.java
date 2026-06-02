package br.com.antonio.league_manager.leagueOfLegends.client;

public record ChampSelectAction(
        int id,
        int actorCellId,
        int championId,
        boolean completed,
        String type
) {
}
