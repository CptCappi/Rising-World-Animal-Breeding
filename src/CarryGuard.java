package animalbreeding;

import net.risingworld.api.Server;
import net.risingworld.api.objects.Player;
import net.risingworld.api.objects.Npc;
import java.util.Map;

public final class CarryGuard {
    static boolean permitted(String uid,String actor,boolean matchedClaim,String role){
        if(uid==null)return false;
        return uid.isBlank() || uid.equals("0") || uid.equals(actor)
            || (matchedClaim && "ozlc-friend".equals(role));
    }
    public static boolean allow(Player player,Npc npc){
        if(player==null || npc==null || player.getDbID()<=0)return false;
        try{
            if(!npc.hasPersistentAttribute("ab2.ownerUid"))return true;
            Object raw=npc.getPersistentAttribute("ab2.ownerUid");
            String uid=raw instanceof String value?value.trim():null;
            if(permitted(uid,player.getUID(),false,null))return true;
            var pos=npc.getPosition();
            boolean ally=false;
            for(var area:Server.getAllAreas()){
                if(!area.isValid() || !"ozlc-guest".equals(area.getDefaultPermission())
                        || !area.isPointInArea(pos))continue;
                Map<Integer,String> roles=area.getAllPlayerPermissions();
                if(roles==null)continue;
                for(var entry:roles.entrySet()){
                    if(!"ozlc-owner".equals(entry.getValue()) || uid==null ||
                            !uid.equals(Server.getPlayerUID(entry.getKey())))continue;
                    if(!permitted(uid,player.getUID(),true,roles.get(player.getDbID())))return deny(player,npc);
                    ally=true;
                }
            }
            if(ally)return true;
        }catch(RuntimeException ex){
            System.err.println("[CarryGuard] Ownership check failed: "+ex.getClass().getSimpleName());
        }
        return deny(player,npc);
    }
    private static boolean deny(Player p,Npc n){
        System.out.println("[CarryGuard] Blocked chicken pickup player="+p.getDbID()+" npc="+n.getGlobalID());
        return false;
    }
}
