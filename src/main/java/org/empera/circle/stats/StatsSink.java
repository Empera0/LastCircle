package org.empera.circle.stats;

import org.bukkit.entity.Player;
import org.empera.circle.game.EliminationCause;

import java.util.Collection;
import java.util.UUID;

/**
 * Receives every stat-relevant match event from the game loop. The game code only talks to
 * this interface; the actual destination is pluggable. Today it's a log-only implementation —
 * when this server joins the network (hub with a lobby/selector), a database- or
 * plugin-message-backed implementation replaces it without touching game logic.
 */
public interface StatsSink {

    default void onMatchStart(String arenaName) {
    }

    /** A player was eliminated. Killer is non-null only for combat kills. */
    default void onElimination(Player victim, EliminationCause cause, Player killer) {
    }

    default void onTeamWin(String teamId, Collection<UUID> members) {
    }

    /** winnerTeamId is null when the match ended without a winner. */
    default void onMatchEnd(String arenaName, String winnerTeamId) {
    }
}
