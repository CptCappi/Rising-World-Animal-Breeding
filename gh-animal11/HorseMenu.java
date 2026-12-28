package animalbreeding;

import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import net.risingworld.api.Plugin;
import net.risingworld.api.Server;
import net.risingworld.api.World;
import net.risingworld.api.definitions.Npcs;
import net.risingworld.api.events.EventMethod;
import net.risingworld.api.events.Listener;
import net.risingworld.api.events.Threading;
import net.risingworld.api.events.player.PlayerKeyEvent;
import net.risingworld.api.events.player.PlayerNpcInteractionEvent;
import net.risingworld.api.events.player.PlayerSpawnEvent;
import net.risingworld.api.objects.Npc;
import net.risingworld.api.objects.Player;
import net.risingworld.api.utils.Key;
import net.risingworld.api.utils.Layer;

public final class HorseMenu implements Listener {
    private static final float RANGE = 5;
    private static final int TARGETS = Layer.getBitmask(Layer.TERRAIN, Layer.WORLD, Layer.CONSTRUCTION,
            Layer.TRANSPARENT_CONSTRUCTION, Layer.OBJECT, Layer.VEHICLE, Layer.DEFAULT, Layer.VEGETATION,
            Layer.NPC, Layer.REMOTEPLAYER);
    private static HorseMenu active;
    private final Plugin plugin;
    private final Map<Player, Long> pending = new HashMap<>();
    private final Method eligible, hasOwner, isOwner, ownerUid, hasPermission, showMenu;

    private HorseMenu(Plugin plugin) throws ReflectiveOperationException {
        this.plugin = plugin;
        eligible = method("eligibleAdult", Npc.class);
        hasOwner = method("hasOwner", Npc.class);
        isOwner = method("isOwner", Player.class, Npc.class);
        ownerUid = method("ownerUid", Npc.class);
        hasPermission = method("hasPermission", String.class, String.class);
        showMenu = method("showAnimalMenu", Player.class, Npc.class);
    }

    private Method method(String name, Class<?>... parameters) throws ReflectiveOperationException {
        Method method = plugin.getClass().getDeclaredMethod(name, parameters);
        method.setAccessible(true);
        return method;
    }

    public static void install(Plugin plugin) {
        try {
            HorseMenu menu = new HorseMenu(plugin);
            plugin.registerEventListener(menu);
            active = menu;
            for (Player player : Server.getAllPlayers()) register(player);
            System.out.println("[AnimalBreeding] gh11 horse and stallion breeding menu bound to N");
        } catch (ReflectiveOperationException error) {
            System.err.println("[AnimalBreeding] Horse menu hook unavailable: " + error);
        }
    }

    public static void stop() {
        if (active == null) return;
        active.pending.clear();
        active = null;
        for (Player player : Server.getAllPlayers()) player.unregisterKeys(Key.N);
    }

    static boolean ridingAnimal(Npcs.Type type, String name) {
        return type == Npcs.Type.Mount && ("horse".equals(name) || "stallion".equals(name));
    }

    private static boolean horse(Npc npc) {
        return npc != null && npc.getDefinition() != null
                && ridingAnimal(npc.getDefinition().type, npc.getDefinition().name);
    }

    static boolean allowNativeInteraction(Object interaction) {
        return active != null && interaction instanceof PlayerNpcInteractionEvent event
                && event.getInteractionType() == Npcs.InteractionType.Default
                && horse(event.getNpc());
    }

    private static void register(Player player) {
        player.registerKeys(Key.N);
        player.setListenForKeyInput(true);
    }

    @EventMethod(Threading.Sync)
    public void onSpawn(PlayerSpawnEvent event) {
        if (active == this) register(event.getPlayer());
    }

    @EventMethod(Threading.Sync)
    public void onKey(PlayerKeyEvent event) {
        if (active != this || event.getKey() != Key.N || !event.isPressed()) return;
        Player player = event.getPlayer();
        if (player.isDead() || !player.isConnected()) return;
        if (player.isOnMount()) {
            open(player, player.getMount());
            return;
        }
        long token = System.nanoTime();
        pending.put(player, token);
        player.raycast(RANGE, TARGETS, false, hit -> {
            if (active != this || !pending.remove(player, token) || System.nanoTime() - token > 1_000_000_000L
                    || !player.isConnected() || player.isDead() || player.isOnMount()
                    || hit == null || !hit.hasCollision() || hit.getLayer() != Layer.NPC
                    || !(hit.getDistance() <= RANGE)) return;
            Npc npc = World.getNpc(hit.getObjectGlobalID());
            if (npc != null && player.getPosition().distance(npc.getPosition()) <= RANGE + 1) open(player, npc);
        });
    }

    private void open(Player player, Npc npc) {
        if (!horse(npc) || npc.isDead()) return;
        try {
            if ((boolean) eligible.invoke(plugin, npc) && (boolean) hasOwner.invoke(plugin, npc)
                    && ((boolean) isOwner.invoke(plugin, player, npc)
                    || (boolean) hasPermission.invoke(plugin, ownerUid.invoke(plugin, npc), player.getUID()))) {
                showMenu.invoke(plugin, player, npc);
            }
        } catch (ReflectiveOperationException error) {
            System.err.println("[AnimalBreeding] Could not open horse breeding menu: " + error);
        }
    }
}
