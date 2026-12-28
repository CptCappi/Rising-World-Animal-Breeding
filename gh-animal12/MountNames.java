package animalbreeding;

import net.risingworld.api.objects.Npc;
import net.risingworld.api.objects.Player;
import net.risingworld.api.definitions.Npcs;
import java.io.Serializable;

/** Keep the native mount name under OZ control. Never infer a claim from a cosmetic name. */
final class MountNames {
    static boolean mount(Npc n){
        var def=n.getDefinition();
        return def!=null && def.type==Npcs.Type.Mount;
    }
    static boolean protectedName(boolean mount,String name){
        return mount && name!=null && name.contains("::");
    }
    static String cosmetic(boolean mount,String name){
        if(!protectedName(mount,name))return name;
        int sep=name.indexOf("::");
        if(sep<=0 || !name.substring(0,sep).matches("[0-9]+"))return name;
        return name.substring(sep+2);
    }
    static String importName(Npc n){
        String name=n.getName();
        return protectedName(mount(n),name)?null:name;
    }
    static void clearName(Npc n,String value){
        if(!protectedName(mount(n),n.getName()))n.setName(value);
    }
    static Serializable display(Npc n,String key){
        var raw=n.getPersistentAttribute(key);
        if("ab2.customName".equals(key) && raw instanceof String s)return cosmetic(mount(n),s);
        return raw;
    }
    // Called after AB has checked ownership and the recipient, before the first transfer write.
    static boolean transferReady(Player from,Npc n){
        if(!protectedName(mount(n),n.getName()))return true;
        from.sendTextMessage("This mount still has a riding claim. Release it by removing the saddle before transferring ownership.");
        return false;
    }
}
