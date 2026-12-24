package animalbreeding;

import java.util.Locale;
import net.risingworld.api.*;
import net.risingworld.api.definitions.Definitions;
import net.risingworld.api.events.*;
import net.risingworld.api.events.player.PlayerCommandEvent;
import net.risingworld.api.objects.*;
import net.risingworld.api.utils.Layer;

public final class Herd implements Listener {
    static final String FOOD="ab2.breedingFeedCount", OWNER="ab2.ownerUid",
        STAMP="haven.birthAttemptMs", CLAIM="haven.milkClaim", NOTICE="haven.nativeNotice";
    public static void install(Plugin plugin){
        plugin.registerEventListener(new Herd());
        Dairy.install(plugin);
        System.out.println("[AnimalBreeding] gh6 herd care enabled");
    }
    public static String species(String name){
        return switch(name.toLowerCase(Locale.ROOT)){
            case "ramshorn" -> "ram";
            case "sheepshorn" -> "sheep";
            default -> name;
        };
    }
    public static String label(String name){
        if(name==null)return null;
        return switch(name.toLowerCase(Locale.ROOT)){
            case "ramshorn" -> "Ram (Shorn)";
            case "sheepshorn" -> "Sheep (Shorn)";
            default -> name;
        };
    }
    public static String food(String name){
        return switch(name){
            case "grass","lettuceleaves" -> "wheat";
            default -> name;
        };
    }
    static String cutLabel(String name){
        return switch(name){
            case "lettuce" -> "Separate into 4 lettuce leaves";
            case "pumpkin" -> "Cut into 6 pumpkin slices";
            default -> null;
        };
    }
    @EventMethod(Threading.Sync)
    public void cutMenu(net.risingworld.api.events.player.PlayerMouseButtonEvent e){
        if(!e.isPressed() || e.getButton()!=net.risingworld.api.utils.MouseButton.Right)return;
        Player p=e.getPlayer();
        if(!p.isCrouching() || p.isDead())return;
        Item held=p.getEquippedItem();
        if(held==null || !held.isValid())return;
        String name=held.getName(),label=cutLabel(name);
        if(label==null)return;
        Inventory inv=p.getInventory();
        int slot=inv.getEquippedItemSlot();
        var type=inv.getEquippedItemSlotType();
        if(slot<0 || type==null)return;
        var once=new java.util.concurrent.atomic.AtomicBoolean();
        long opened=System.nanoTime();
        p.showContextMenu(new String[]{label,"Cancel"},choice->{
            if(!once.compareAndSet(false,true) || !label.equals(choice) || !p.isConnected() || p.isDead())return;
            if(System.nanoTime()-opened>30_000_000_000L){
                p.sendTextMessage("Please reopen the cutting menu.");return;
            }
            cut(p,name,slot,type);
        });
    }
    static synchronized void cut(Player p,String name,int slot,Inventory.SlotType type){
        Inventory inv=p.getInventory();
        if(cutLabel(name)==null || inv.getEquippedItemSlot()!=slot || inv.getEquippedItemSlotType()!=type)return;
        Item source=inv.getItem(slot,type);
        if(source==null || !source.isValid() || !name.equals(source.getName()) || source.getStack()!=1)return;
        boolean lettuce=name.equals("lettuce");
        int amount=lettuce?4:6;
        String output=lettuce?"lettuceleaves":"pumpkinslice";
        // These are the two supported cuts. Their native Cut metadata may not
        // populate through the server API even when the items are available.
        var target=Definitions.getItemDefinition(output);
        if(target==null || !output.equals(target.name) || target.stacksize<amount){
            p.sendTextMessage("Cutting recipe unavailable. Kept the whole item.");return;
        }
        var bag=Inventory.SlotType.Inventory;
        int dest=-1;
        for(int i=0;i<inv.getSlotCount(bag);i++){
            if(inv.getItem(i,bag)==null){dest=i;break;}
        }
        if(dest<0){p.sendTextMessage("Free one backpack slot for the portions.");return;}
        Item result=inv.addItemToSlot(target.id,0,amount,dest,bag);
        if(result==null || !result.isValid()){
            p.sendTextMessage("Could not place portions in the backpack.");return;
        }
        boolean done=false;
        try{
            done=result.getStack()==amount && output.equals(result.getName()) && source.isValid()
                && source.getStack()==1 && inv.removeItem(slot,type);
        }finally{
            if(!done && !inv.removeItem(dest,bag))System.err.println("[AnimalBreeding] Cutting rollback failed");
            inv.syncWithClient();
        }
        p.sendTextMessage(done?(lettuce?"Added 4 lettuce leaves.":"Added 6 pumpkin slices."):"Cutting cancelled.");
    }

    static int portion(int count,int stack){
        return Math.min(5-Math.clamp(count,0,5),Math.max(0,stack));
    }
    static boolean flag(Npc n,String key){
        return Boolean.TRUE.equals(n.getPersistentAttribute(key));
    }
    static int count(Npc n){
        Object value=n.getPersistentAttribute(FOOD);
        return value instanceof Number x ? Math.clamp(x.intValue(),0,5) : 0;
    }
    public static synchronized void feed(Player p,Npc n,Item item){
        if(!p.isConnected() || p.isDead() || !item.isValid() || !(p.getPosition().distance(n.getPosition())<=5.5f))return;
        if(n.isPregnant() || flag(n,"ab2.pregnant") || flag(n,"ab2.mating")){
            p.sendTextMessage("Already mating or pregnant. No breeding food needed.");return;
        }
        int before=count(n),stack=item.getStack(),take=portion(before,stack);
        if(take==0)return;
        if(take==stack)item.destroy(); else item.setStack(stack-take);
        n.setPersistentAttribute(FOOD,before+take);
        p.getInventory().syncWithClient();
        p.sendTextMessage("Fed "+take+" ("+(before+take)+"/5). "+
            (before+take==5?"Food complete. Choose Breed with a ready mate within 40 m.":"Right-click again with more food."));
        if(n.getHunger()<80)n.setHunger(80);
    }
    public static void observe(Npc n){
        var definition=n.getDefinition();
        if(definition==null || !"cow".equals(definition.name))return;
        if(!n.isPregnant()){
            if(n.hasAttribute(NOTICE))n.deleteAttribute(NOTICE);
            return;
        }
        if(n.hasAttribute(NOTICE))return;
        String uid=n.getPersistentAttribute(OWNER);
        Player p=Server.getPlayerByUID(uid);
        if(p!=null && p.isConnected()){
            p.sendTextMessage("Cow #"+n.getGlobalID()+" has a natural pregnancy. Aim at her and use /herd for details.");
            n.setAttribute(NOTICE,true);
        }
    }
    static boolean available(long stamp,long claimed,boolean pending){
        return !pending && stamp>0 && stamp!=claimed;
    }
    static long stamp(Npc n,String key){
        Object v=n.getPersistentAttribute(key);
        return v instanceof Number x?x.longValue():0;
    }
    @EventMethod(Threading.Sync)
    public void command(PlayerCommandEvent e){
        String cmd=e.getCommand().strip();
        boolean milk=cmd.equalsIgnoreCase("/milk");
        if(!milk && !cmd.equalsIgnoreCase("/herd"))return;
        e.setCancelled(true);
        Player p=e.getPlayer();
        p.raycast(5f,Layer.getBitmask(21),true,r->{
            if(!p.isConnected() || p.isDead())return;
            Npc n=r!=null && r.hasCollision() && r.getDistance()<=5 ? World.getNpc(r.getObjectGlobalID()):null;
            if(n==null || n.isDead() || !(p.getPosition().distance(n.getPosition())<=5.5f)
                || !p.getUID().equals(n.getPersistentAttribute(OWNER))){
                p.sendTextMessage("Aim at your own animal within 5 m.");return;
            }
            inspect(p,n,milk);
        });
    }
    static synchronized void inspect(Player p,Npc n,boolean milk){
        String type=n.getDefinition().name;
        boolean cow="cow".equals(type),preg=flag(n,"ab2.pregnant");
        long birth=stamp(n,STAMP);
        boolean ready=cow && available(birth,stamp(n,CLAIM),preg || n.hasPersistentAttribute("haven.unconfirmed") || n.hasPersistentAttribute("ab2.pregnantSinceMs") || flag(n,"ab2.birthInProgress"));
        if(!milk){
            p.sendTextMessage(label(type)+" #"+n.getGlobalID()+" | Food "+count(n)+"/5 | "+
                (n.isPregnant()?"Natural pregnancy":preg?"Plugin pregnancy":flag(n,"ab2.mating")?"Mating":"Not pregnant")+
                (cow?(ready?" | /milk ready":" | No plugin milk"):""));
            return;
        }
        if(!ready){p.sendTextMessage("No plugin milk available. Natural births use normal bucket milking.");return;}
        Item b=p.getEquippedItem();
        if(b==null || !b.isValid() || !"bucketwood".equals(b.getName()) || b.getStatus()!=0 || b.getValue()!=0 || b.getStack()!=1
            || !Float.isFinite(b.getDefinition().maxvalue) || b.getDefinition().maxvalue<=0){
            p.sendTextMessage("Equip one empty wooden bucket.");return;
        }
        float amount=b.getDefinition().maxvalue/4f;
        n.setPersistentAttribute(CLAIM,birth);
        b.setStatus((short)50);
        b.setValue(amount);
        p.getInventory().syncWithClient();
        p.sendTextMessage("Collected a quarter-bucket of milk.");
    }
}
