package animalbreeding;
import java.lang.reflect.Method;
import java.util.HashSet;
import net.risingworld.api.World;
import net.risingworld.api.objects.Npc;
import net.risingworld.api.utils.Vector3f;

public final class HavenBirth {
    private static final String ATTEMPT="haven.birthAttemptMs";
    public static boolean pending(Object obj){
        if(!(obj instanceof Npc parent)||!parent.hasPersistentAttribute(ATTEMPT))return false;
        Object stamp=parent.getPersistentAttribute(ATTEMPT);
        return stamp!=null && stamp.equals(parent.getPersistentAttribute("ab2.pregnantSinceMs"));
    }
    public static Object spawn(Method method,Object receiver,Object[] args,Object obj)throws Exception {
        Npc parent=(Npc)obj;
        Number stamp=parent.getPersistentAttribute("ab2.pregnantSinceMs");
        if(stamp==null)throw new IllegalStateException("Missing pregnancy timestamp");
        short type=((Number)args[0]).shortValue();
        Vector3f point=(Vector3f)args[2];
        HashSet<Long> existing=new HashSet<>();
        for(Npc npc:World.getAllNpcs())if(npc!=null && npc.getTypeID()==type)existing.add(npc.getGlobalID());
        // Reserve this pregnancy before spawning. Never blindly retry after a partial success.
        parent.setPersistentAttribute("haven.unconfirmed",stamp);
        parent.setPersistentAttribute(ATTEMPT,stamp);
        Npc baby=(Npc)method.invoke(receiver,args);
        if(baby!=null){parent.deletePersistentAttribute("haven.unconfirmed");return baby;}
        for(Npc npc:World.getAllNpcs()){
            if(npc==null || npc.getTypeID()!=type || existing.contains(npc.getGlobalID()))continue;
            Vector3f pos=npc.getPosition();
            if(Math.abs(pos.x-point.x)>1 || Math.abs(pos.y-point.y)>2 || Math.abs(pos.z-point.z)>1)continue;
            if(baby!=null)throw new IllegalStateException("Ambiguous newborn for "+parent.getGlobalID());
            baby=npc;
        }
        if(baby==null)System.err.println("[HavenBirth] Unconfirmed spawn, retries paused for "+parent.getGlobalID());
        else {
            parent.deletePersistentAttribute("haven.unconfirmed");
            System.out.println("[HavenBirth] Matched newborn "+baby.getGlobalID());
        }
        return baby;
    }
}
