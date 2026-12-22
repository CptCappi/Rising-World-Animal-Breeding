package animalbreeding;

import java.nio.file.Path;
import java.util.*;
import net.risingworld.api.*;
import net.risingworld.api.events.*;
import net.risingworld.api.events.player.PlayerObjectInteractionEvent;
import net.risingworld.api.events.player.PlayerMouseButtonEvent;
import net.risingworld.api.utils.Layer;
import net.risingworld.api.utils.MouseButton;
import net.risingworld.api.events.player.world.*;
import net.risingworld.api.objects.*;
import net.risingworld.api.objects.world.ObjectElement;
import static animalbreeding.MilkStore.*;

public final class Dairy implements Listener {
    private static Dairy active;
    private final Plugin plugin;
    private final MilkStore store;
    private final MilkSurface surfaces=new MilkSurface();
    private final ArrayDeque<Long> queue=new ArrayDeque<>();
    private boolean graphics=true;
    private final Map<Player,Long> clicks=new WeakHashMap<>(), transferred=new WeakHashMap<>();
    private Dairy(Plugin p)throws Exception{
        plugin=p;
        String world=Base64.getUrlEncoder().withoutPadding().encodeToString(World.getName().getBytes(java.nio.charset.StandardCharsets.UTF_8));
        store=new MilkStore(Path.of(p.getPath(),"Dairy",world));
    }
    public static void install(Plugin p){
        try{
            Dairy d=new Dairy(p);
            p.registerEventListener(d);
            active=d;
            p.executeDelayed(2f,d::tick);
            System.out.println("[Dairy] gh6 ready, stored="+d.store.records.size()+" locked="+d.store.frozen.size());
        }catch(Exception ex){System.err.println("[Dairy] Storage disabled: "+ex);}
    }
    public static void stop(){
        Dairy d=active;active=null;
        if(d!=null)try{d.surfaces.close();}catch(Exception ex){System.err.println("[Dairy] Cleanup: "+ex);}
    }
    private void tick(){
        if(active!=this || !graphics)return;
        try{
            if(queue.isEmpty())queue.addAll(store.records.keySet());
            if(queue.isEmpty())return;
            Player[] players=Server.getAllPlayers();
            for(int i=0;i<16 && !queue.isEmpty();i++){
                Vessel v=store.records.get(queue.remove());
                if(v!=null)surfaces.refresh(v,World.getObject(v.id(),v.x(),v.y(),v.z()),players);
            }
        }catch(Exception|LinkageError ex){visualError(ex);}
        finally{if(active==this && graphics)plugin.executeDelayed(2f,this::tick);}
    }
    private void visualError(Throwable ex){
        graphics=false;
        System.err.println("[Dairy] Surfaces disabled, storage still available: "+ex);
        try{surfaces.close();}catch(Exception ignored){}
    }
    private boolean reserved(long id){return store.records.containsKey(id)||store.frozen.contains(id);}
    private void guard(PlayerObjectEvent e){
        if(active==this && reserved(e.getGlobalID())){
            e.setCancelled(true);
            e.getPlayer().sendTextMessage("Empty the milk container first.");
        }
    }
    @EventMethod(Threading.Sync) public void status(PlayerChangeObjectStatusEvent e){guard(e);}
    @EventMethod(Threading.Sync) public void info(PlayerChangeObjectInfoEvent e){guard(e);}
    @EventMethod(Threading.Sync) public void pickup(PlayerRemoveObjectEvent e){guard(e);}
    @EventMethod(Threading.Sync) public void destroy(PlayerDestroyObjectEvent e){guard(e);}
    @EventMethod(Threading.Sync) public void creative(PlayerCreativeRemoveObjectEvent e){guard(e);}
    @EventMethod(Threading.Sync) public void hit(PlayerHitObjectEvent e){guard(e);}
    private boolean allowed(Player p,ObjectElement o){
        if(!p.isConnected() || p.isDead() || !(p.getPosition().distance(o.getWorldPosition())<=5))return false;
        if(p.isAdmin())return true;
        if(!Boolean.TRUE.equals(p.getPermissionValue("general_useallobjects",true)))return false;
        // Keep the player and target under the same permission profiles, including nested areas.
        for(Area a:Server.getAllAreas()){
            boolean in=a.isPointInArea(p.getPosition()),target=a.isPointInArea(o.getWorldPosition());
            if(in!=target || (target && "haven-harbor".equalsIgnoreCase(a.getDefaultPermission())))return false;
        }
        return !"haven-harbor".equalsIgnoreCase(p.getActiveAreaPermission());
    }
    static int contents(Item b){
        return b==null || !b.isValid() || !"bucketwood".equals(b.getName()) ? -1 :
            bucket(b.getName(),b.getStack(),b.getStatus(),b.getValue(),b.getDefinition().maxvalue);
    }
    static boolean matchesButton(MouseButton button,int held){
        return (button==MouseButton.Left && held>0 && held<=4) || (button==MouseButton.Right && held==0);
    }
    static boolean canClick(int held,boolean stored){
        return held>0 || (held==0 && stored);
    }
    @EventMethod(Threading.Sync)
    public void bucketClick(PlayerMouseButtonEvent e){
        if(active!=this || !e.isPressed())return;
        Player p=e.getPlayer();
        int held=contents(p.getEquippedItem());
        if(!matchesButton(e.getButton(),held) || p.isDead())return;
        long token=System.nanoTime();
        clicks.put(p,token);
        int mask=Layer.getBitmask(Layer.TERRAIN,Layer.WORLD,Layer.CONSTRUCTION,Layer.TRANSPARENT_CONSTRUCTION,
            Layer.OBJECT,Layer.VEHICLE,Layer.DEFAULT,Layer.VEGETATION,Layer.NPC,Layer.REMOTEPLAYER);
        p.raycast(5f,mask,false,hit->{
            if(active!=this || !clicks.remove(p,token) || !p.isConnected() || System.nanoTime()-token>1_000_000_000L
               || hit==null || !hit.hasCollision() || hit.getLayer()!=Layer.OBJECT || !(hit.getDistance()<=5))return;
            var chunk=hit.getObjectChunkPosition();
            long id=hit.getObjectGlobalID();
            if(chunk==null || id<=0 || !canClick(held,reserved(id)))return;
            ObjectElement o=World.getObject(id,chunk.x,chunk.y,chunk.z);
            Item b=p.getEquippedItem();
            if(o==null || !o.isValid() || o.getGlobalID()!=id || o.getDefinition()==null ||
               capacity(o.getDefinition().name)==0 || contents(b)!=held)return;
            transfer(p,o,b);
        });
    }
    @EventMethod(Threading.Sync)
    public void use(PlayerObjectInteractionEvent e){
        if(active!=this || e.isCancelled() || e.getObjectDefinition()==null)return;
        String type=e.getObjectDefinition().name;
        int cap=capacity(type);
        if(cap==0)return;
        long id=e.getGlobalID();
        Player p=e.getPlayer();
        Item b=p.getEquippedItem();
        boolean emptyHand=b==null || !b.isValid();
        boolean milk=!emptyHand && "bucketwood".equals(b.getName()) && b.getStatus()==50;
        if(!reserved(id) && !milk && !emptyHand)return;
        ObjectElement o=e.getObject();
        if(!reserved(id) && !milk && o!=null && o.getStatus()!=0)return;
        e.setCancelled(true);
        if(o==null || !o.isValid() || o.getGlobalID()!=id)return;
        transfer(p,o,b);
    }
    private void transfer(Player p,ObjectElement o,Item b){
        if(!allowed(p,o))return;
        long id=o.getGlobalID();
        String type=o.getDefinition().name;
        int cap=capacity(type);
        boolean emptyHand=b==null || !b.isValid();
        if(o.getStatus()!=0){
            p.sendTextMessage("Water present. Milk cannot mix with water.");return;
        }
        Vessel key=new Vessel(id,o.getCreationDate(),o.getChunkPositionX(),o.getChunkPositionY(),o.getChunkPositionZ(),type,0);
        Vessel v=store.records.getOrDefault(id,key);
        if(!key.equals(v.with(0)) || store.frozen.contains(id)){
            p.sendTextMessage("Milk storage locked for admin review.");return;
        }
        if(emptyHand){report(p,v);return;}
        float max=b.getDefinition().maxvalue;
        int held=bucket(b.getName(),b.getStack(),b.getStatus(),b.getValue(),max);
        if(held<0){p.sendTextMessage("Use one empty wooden bucket or one holding milk.");return;}
        if(held>0 && v.units()==cap){p.sendTextMessage("Milk container full.");return;}
        // A single input can also reach the interaction listener. Never immediately undo a transfer.
        long now=System.nanoTime();
        Long previous=transferred.get(p);
        if(previous!=null && now-previous<350_000_000L)return;
        transferred.put(p,now);
        clicks.remove(p);
        Vessel next;
        try{
            next=store.move(v,held,left->{
                b.setStatus((short)(left==0?0:50));
                b.setValue(max*left/4f);
                if(!b.isValid() || bucket(b.getName(),b.getStack(),b.getStatus(),b.getValue(),max)!=left)
                    throw new IllegalStateException("Bucket update failed");
            });
        }catch(Exception ex){
            System.err.println("[Dairy] Transfer stopped for "+id+": "+ex);
            p.sendTextMessage("Transfer stopped. Ask an admin to check container #"+id+".");return;
        }finally{p.getInventory().syncWithClient();}
        report(p,next);
        if(graphics)try{
            surfaces.clear(id);
            surfaces.refresh(next,o,Server.getAllPlayers());
        }catch(Exception|LinkageError ex){visualError(ex);}
    }
    private void report(Player p,Vessel v){
        p.sendTextMessage("Milk "+amount(v.units())+" / "+amount(capacity(v.type()))+" buckets");
    }
}
