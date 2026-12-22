package animalbreeding;
import java.util.*;
import net.risingworld.api.World;
import net.risingworld.api.objects.*;

public final class HavenScan {
    private static final Npc[] EMPTY = new Npc[0];
    private static final Map<Short,Boolean> types = new HashMap<>();
    private static final LinkedHashSet<Long> known = new LinkedHashSet<>();
    private static long[] ids = new long[0];
    private static int cursor;
    private static long next, lastError;
    private static int rounds;
    public static Npc[] nearby(Player p) {
        var pos = p.getPosition();
        if (pos == null) return EMPTY;
        Npc[] a = World.getAllNpcsInRange(pos, 3f);
        return a == null ? EMPTY : a;
    }
    public static boolean chicken(Npc n) {
        if (n == null) return false;
        short type = n.getTypeID();
        Boolean cached = types.get(type);
        if (cached != null) return cached;
        var def = n.getDefinition();
        if (def == null || def.name == null) return false;
        boolean result = "chicken".equalsIgnoreCase(def.name.trim());
        types.put(type, result);
        return result;
    }
    // Main-thread only. Cache IDs for scheduling, never authority or native handles.
    public static Npc[] batch(Object plugin) {
        long now = System.nanoTime();
        if (cursor >= ids.length && now >= next) {
            Npc[] all = World.getAllNpcs();
            if (all == null) return EMPTY;
            ids = new long[all.length];
            int used = 0;
            for (Npc n : all) if (n != null) ids[used++] = n.getGlobalID();
            ids = Arrays.copyOf(ids, used);
            cursor = 0;
            next = now + 10_000_000_000L;
            if (++rounds == 1) System.out.println("[HavenScan] batched animal checks active, NPCs=" + used);
        }
        Set<Long> work = new LinkedHashSet<>();
        Iterator<Long> it = known.iterator();
        for (int i=0; i<8 && it.hasNext(); i++) { work.add(it.next()); it.remove(); }
        for (int i=0; i<48 && cursor<ids.length; i++) work.add(ids[cursor++]);
        List<Npc> owned = new ArrayList<>();
        for (long id : work) {
            try {
                Npc n = World.getNpc(id);
                if (n == null || n.getGlobalID()!=id || n.isDead() || !n.hasPersistentAttribute("ab2.ownerUid")) {
                    known.remove(id);
                    continue;
                }
                known.add(id);
                owned.add(n);
                if (n.hasPersistentAttribute("ab2.pregnant")) PregnancyBirthFeature.check(plugin,n);
                Herd.observe(n);
            } catch (Exception ex) {
                if (now >= lastError) {
                    System.err.println("[HavenScan] NPC " + id + " check failed: " + ex);
                    lastError = now + 30_000_000_000L;
                }
            }
        }
        return owned.toArray(EMPTY);
    }
}
