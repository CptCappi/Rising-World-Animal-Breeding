package net.risingworld.api;
import net.risingworld.api.objects.Npc;
public final class World {
    public static Npc[] roster = new Npc[6259];
    public static int scans;
    public static Npc[] getAllNpcs(){scans++;return roster;}
}
