package org.empera.circle.listener;

import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.empera.circle.game.GameManager;
import org.empera.circle.game.GameState;

public class CountdownFreezeListener implements Listener {

    private final GameManager gameManager;

    public CountdownFreezeListener(GameManager gameManager) {
        this.gameManager = gameManager;
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (gameManager.getState() != GameState.STARTING) {
            return;
        }
        if (!event.hasExplicitlyChangedPosition()) {
            return;
        }
        // Pin the player's position but keep the new look direction so the freeze doesn't
        // fight the camera (cancelling outright would snap head rotation back too).
        Location from = event.getFrom();
        Location to = event.getTo();
        event.setTo(new Location(from.getWorld(), from.getX(), from.getY(), from.getZ(),
                to.getYaw(), to.getPitch()));
    }
}
