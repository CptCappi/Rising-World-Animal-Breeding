package net.risingworld.api.definitions;
public final class Npcs {
    public enum Type { Mount, Animal }
    public static final class NpcDefinition {
        public String name = "cow";
        public Type type = Type.Animal;
    }
}
