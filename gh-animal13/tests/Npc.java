package net.risingworld.api.objects;
import net.risingworld.api.definitions.Npcs.NpcDefinition;
import java.io.Serializable;
import java.util.*;
public final class Npc {
    public static int gets, probes;
    public final Map<String,Serializable> data = new HashMap<>();
    public final NpcDefinition def = new NpcDefinition();
    public boolean dead;
    private String name = "";
    private final long id;
    public Npc(long id){this.id=id;}
    public long getGlobalID(){return id;}
    public String getName(){return name;}
    public void setName(String v){name=v;}
    public NpcDefinition getDefinition(){return def;}
    public boolean isDead(){return dead;}
    public boolean hasPersistentAttribute(String key){probes++;return data.containsKey(key);}
    public Serializable getPersistentAttribute(String key){gets++;return data.get(key);}
    public void setPersistentAttribute(String key,Serializable v){data.put(key,v);}
}
