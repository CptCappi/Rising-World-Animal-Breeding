package net.risingworld.api.events.player;
import net.risingworld.api.objects.Player;
public final class PlayerConnectEvent {
    private final Player player;
    public PlayerConnectEvent(Player player){this.player=player;}
    public Player getPlayer(){return player;}
}
