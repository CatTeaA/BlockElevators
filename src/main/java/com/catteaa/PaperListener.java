package com.catteaa;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

import com.destroystokyo.paper.event.player.PlayerJumpEvent;

public final class PaperListener implements Listener {

    @EventHandler
    public void onPlayerJump(PlayerJumpEvent event) {
        BlockElevatorsListener.handleElevatorUp(event.getPlayer(), event.getFrom());
    }

}
