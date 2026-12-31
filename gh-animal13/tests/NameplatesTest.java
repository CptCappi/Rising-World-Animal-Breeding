import net.risingworld.api.Server;
import net.risingworld.api.World;
import net.risingworld.api.objects.*;
import net.risingworld.api.definitions.Npcs;
import net.risingworld.api.events.player.PlayerConnectEvent;
import java.lang.reflect.*;
import java.util.*;

public final class NameplatesTest {
    static Object plugin;
    static Method sync;
    static Map<?,?> labels;
    static Class<?> gate;

    static void reset() throws Exception {
        var m=gate.getDeclaredMethod("reset");
        m.setAccessible(true);
        m.invoke(null);
    }
    static void join(Player p) throws Exception {
        plugin.getClass().getMethod("onConnect",PlayerConnectEvent.class)
                .invoke(plugin,new PlayerConnectEvent(p));
    }
    static void expire() throws Exception {
        var f=gate.getDeclaredField("lastScan");
        f.setAccessible(true);
        f.setLong(null,System.nanoTime()-7_000_000_000L);
    }
    static void poll(String label,int ticks,int scans) throws Exception {
        int before=World.scans, oldGets=Npc.gets, oldProbes=Npc.probes;
        for(int i=0;i<ticks;i++)sync.invoke(plugin);
        int hits=World.scans-before, gets=Npc.gets-oldGets, probes=Npc.probes-oldProbes;
        System.out.printf("%s polls=%d scans=%d gets=%d probes=%d labels=%d%n",
                label,ticks,hits,gets,probes,labels.size());
        assert hits==scans : label+" expected "+scans+" scans";
        if(scans==0)assert gets==0 && probes==0 : label+" performed attribute work";
    }
    static void seed(){
        for(int i=0;i<World.roster.length;i++){
            Npc n=World.roster[i]=new Npc(i+1);
            if(i<167){
                n.data.put("ab2.ownerUid","uid");
                n.data.put("ab2.ownerName","Example");
                if(i<47)n.data.put("ab2.customName","Pet"+i);
            }
        }
    }
    public static void main(String[] args) throws Exception {
        boolean baseline=Boolean.parseBoolean(args[1]);
        Class<?> c=Class.forName("animalbreeding.AnimalBreeding");
        plugin=c.getConstructor().newInstance();
        sync=c.getDeclaredMethod(args[0]);
        sync.setAccessible(true);
        Field plates=c.getDeclaredField("nameplates");
        plates.setAccessible(true);
        labels=(Map<?,?>)plates.get(plugin);
        seed();
        Player a=new Player("one",1),b=new Player("two",2);
        if(baseline){
            poll("gh12 idle",8,8);
            assert Npc.gets==8*(3*167+47);
            Server.players=new Player[]{a};
            poll("gh12 occupied",8,8);
            assert Npc.gets==16*(3*167+47);
            assert a.visible.size()==167;
            return;
        }
        gate=Class.forName("animalbreeding.NameplateRefresh");
        reset();
        poll("gh13 idle",8,0);
        Server.players=new Player[]{a};
        join(a);
        poll("first player",1,1);
        assert a.visible.size()==167 && labels.size()==167;
        assert a.visible.get(1L).text.contains("Pet0");
        poll("before deadline",7,0);
        assert Npc.gets==548 && Npc.probes==6593;
        expire();
        poll("refresh due",1,1);
        Server.players=new Player[]{a,b};
        join(b);
        poll("second player",1,1);
        assert b.visible.size()==167;
        Server.players=new Player[]{b};
        poll("first player leaves",1,1);
        var old=new ArrayList<>(b.visible.values());
        Server.players=new Player[0];
        poll("empty again",8,0);
        assert labels.isEmpty() && old.stream().noneMatch(t->t.active);
        b=new Player("two",3);
        Server.players=new Player[]{b};
        join(b);
        poll("same UID rejoins",1,1);
        assert b.visible.size()==167;
        b=new Player("two",4);
        Server.players=new Player[]{b};
        join(b);
        poll("fast reconnect",1,1);
        assert b.visible.size()==167;
        var lost=b.visible.get(1L);
        World.roster[0].data.remove("ab2.ownerUid");
        World.roster[1].dead=true;
        World.roster[2]=null;
        World.roster[3].data.put("ab2.customName","Changed");
        World.roster[4].def.type=Npcs.Type.Mount;
        World.roster[4].setName("123::Preserved");
        World.roster[50].setName("Imported");
        expire();
        poll("reconcile",1,1);
        assert !lost.active && !b.visible.containsKey(1L);
        assert !b.visible.containsKey(2L) && !b.visible.containsKey(3L);
        assert b.visible.size()==164 && labels.size()==164;
        assert b.visible.get(4L).text.contains("Changed");
        assert World.roster[4].getName().equals("123::Preserved");
        assert b.visible.get(51L).text.contains("Imported");
        assert World.roster[50].getName().isEmpty();
        Server.players=new Player[0];
        poll("final empty",1,0);
        assert labels.isEmpty();
        reset();
        System.out.println("All synthetic nameplate checks passed.");
    }
}
