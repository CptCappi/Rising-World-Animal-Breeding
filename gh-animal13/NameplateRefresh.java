package animalbreeding;

import java.util.Collection;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import net.risingworld.api.Server;
import net.risingworld.api.objects.Player;

/** Schedule only cosmetic reconciliation. Never retain player/NPC handles or ownership. */
final class NameplateRefresh {
    private static final long PERIOD = 6_000_000_000L;
    private static final ConcurrentLinkedQueue<String> joins = new ConcurrentLinkedQueue<>();
    private static final Set<String> rejoined = new HashSet<>();
    private static Set<String> previous = Set.of();
    private static long lastScan;

    // The connection callback may run off the main thread.
    static void joined(String uid) {
        if (uid != null) joins.offer(uid);
    }

    static void reset() {
        joins.clear();
        previous = Set.of();
        rejoined.clear();
        lastScan = 0;
    }

    static void enable() {
        reset();
        System.out.println("[AnimalBreeding] gh13 nameplates active (idle scans off, periodic refresh 6s)");
    }

    // Runs before the original World.getAllNpcs() on the scheduled main-thread callback.
    static boolean due() {
        Player[] online = Server.getAllPlayers();
        Set<String> connected = new HashSet<>();
        if (online != null) {
            for (Player player : online) {
                if (player != null && player.isConnected()) {
                    String uid = player.getUID();
                    if (uid != null) connected.add(uid);
                }
            }
        }
        return decide(connected, System.nanoTime());
    }

    static boolean decide(Set<String> connected, long now) {
        rejoined.clear();
        for (String uid; (uid = joins.poll()) != null; ) {
            if (previous.contains(uid) && connected.contains(uid)) rejoined.add(uid);
        }
        boolean changed = !previous.equals(connected);
        previous = connected;
        if (connected.isEmpty()) return changed; // clear the old labels once
        if (!changed && rejoined.isEmpty() && now - lastScan < PERIOD) return false;
        lastScan = now;
        return true;
    }

    static boolean empty() {
        return previous.isEmpty();
    }

    // A disconnect and reconnect can both occur between two scheduled ticks.
    static boolean prune(Set<?> viewers, Collection<?> active) {
        boolean removed = viewers.removeAll(rejoined);
        return viewers.retainAll(active) || removed;
    }
}
