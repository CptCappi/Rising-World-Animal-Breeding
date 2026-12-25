package animalbreeding;
import net.risingworld.api.events.player.PlayerHitNpcEvent;
import net.risingworld.api.events.npc.NpcDamageEvent;
import net.risingworld.api.objects.*;
public final class HitLink {
    private static final ThreadLocal<HitLink> pending=new ThreadLocal<>();
    final PlayerHitNpcEvent event;
    final long time=System.nanoTime();
    HitLink(PlayerHitNpcEvent e){ event=e; }
    public static void begin(PlayerHitNpcEvent e){
        pending.remove();
        if(e!=null && !e.isCancelled()) pending.set(new HitLink(e));
    }
    public static Player resolve(Player prior,NpcDamageEvent damage){
        HitLink h=pending.get();
        pending.remove();
        if(h==null || damage.getCause()!=NpcDamageEvent.Cause.HitByPlayer) return prior;
        var e=h.event;
        if(System.nanoTime()-h.time>250_000_000L || e.isCancelled() || e.getDamage()<=0 ||
           e.getNpc()==null || e.getNpc().getGlobalID()!=damage.getNpc().getGlobalID()) return prior;
        return e.getPlayer();
    }
}
