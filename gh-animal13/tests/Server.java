package net.risingworld.api;
import net.risingworld.api.objects.Player;
public final class Server {
    public static Player[] players = {};
    public static Player[] getAllPlayers(){return players;}
    public static String getLastKnownPlayerName(String uid){return "OfflineOwner";}
}
