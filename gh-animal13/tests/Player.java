package net.risingworld.api.objects;
import net.risingworld.api.worldelements.GameObject;
import net.risingworld.api.worldelements.Text3D;
import java.util.*;
public final class Player {
    private final int id;
    private final String uid;
    public boolean connected = true;
    public final Map<Long, Text3D> visible = new HashMap<>();
    public Player(String uid, int id){this.uid=uid;this.id=id;}
    public String getUID(){return uid;}
    public int getID(){return id;}
    public void setListenForMouseInput(boolean listen){}
    public boolean isConnected(){return connected;}
    public void addGameObject(GameObject obj){
        Text3D label = (Text3D)obj;
        assert connected && label.active;
        if(visible.put(label.npc,label)!=null)throw new AssertionError("Duplicate label "+label.npc);
    }
    public void removeGameObject(GameObject obj){
        Text3D label=(Text3D)obj;
        visible.remove(label.npc,label);
    }
}
