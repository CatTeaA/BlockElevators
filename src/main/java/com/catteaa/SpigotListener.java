package com.catteaa;

import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

public class SpigotListener implements Listener {

    private static final double VERTICAL_EPSILON = 0.2;
    private static final double HORIZONTAL_EPSILON = 0.15;

    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        final Location from = event.getFrom();
        final Location to = event.getTo();
        if (to.getY() - from.getY() > VERTICAL_EPSILON
                && Math.abs(to.getX() - from.getX()) <= HORIZONTAL_EPSILON
                && Math.abs(to.getZ() - from.getZ()) <= HORIZONTAL_EPSILON) {
            BlockElevatorsListener.handleElevatorUp(event.getPlayer(), from);
        }
    }

}
