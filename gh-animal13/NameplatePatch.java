import java.lang.classfile.*;
import java.lang.classfile.instruction.*;
import java.lang.constant.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;
import static java.lang.constant.ConstantDescs.*;

class NameplatePatch {
    static final ClassDesc gate = ClassDesc.of("animalbreeding.NameplateRefresh");
    static final ClassDesc plugin = ClassDesc.of("animalbreeding.AnimalBreeding");
    static final MethodTypeDesc noop = MethodTypeDesc.of(CD_void);
    static final MethodTypeDesc predicate = MethodTypeDesc.of(CD_boolean);
    static final Map<String,Integer> edits = new TreeMap<>();
    static void hit(String n) { edits.merge(n, 1, Integer::sum); }

    static byte[] patch(byte[] bytes) {
        ClassFile cf = ClassFile.of();
        for (String method : List.of("onEnable", "onDisable", "onConnect", "syncAllNameplates")) {
            bytes = cf.transformClass(cf.parse(bytes), ClassTransform.transformingMethodBodies(
                m -> m.methodName().equalsString(method), new CodeTransform() {
                    public void atStart(CodeBuilder b) {
                        switch (method) {
                            case "onEnable" -> { b.invokestatic(gate, "enable", noop); hit("enable"); }
                            case "onDisable" -> { b.invokestatic(gate, "reset", noop); hit("disable"); }
                            case "syncAllNameplates" -> {
                                b.invokestatic(gate, "due", predicate)
                                 .ifThen(Opcode.IFEQ, x -> x.return_());
                                b.invokestatic(gate, "empty", predicate)
                                 .ifThen(Opcode.IFNE, x -> x.aload(0)
                                     .invokevirtual(plugin, "clearAllNameplates", noop).return_());
                                hit("guard");
                            }
                        }
                    }
                    public void accept(CodeBuilder b, CodeElement e) {
                        if (e instanceof InvokeInstruction i) {
                            String owner = i.owner().asInternalName();
                            if (method.equals("onConnect") && owner.equals("net/risingworld/api/objects/Player")
                                    && i.name().equalsString("getUID") && i.type().equalsString("()Ljava/lang/String;")) {
                                b.with(e).dup().invokestatic(gate, "joined", MethodTypeDesc.of(CD_void, CD_String));
                                hit("join");
                                return;
                            }
                            if (method.equals("syncAllNameplates") && owner.equals("java/util/Set")
                                    && i.name().equalsString("retainAll") && i.type().equalsString("(Ljava/util/Collection;)Z")) {
                                b.invokestatic(gate, "prune", MethodTypeDesc.ofDescriptor("(Ljava/util/Set;Ljava/util/Collection;)Z"));
                                hit("prune");
                                return;
                            }
                        }
                        b.with(e);
                    }
                }));
        }
        if (!edits.equals(Map.of("enable",1,"disable",1,"guard",1,"join",1,"prune",1))
                || !cf.verify(bytes).isEmpty()) throw new AssertionError(edits+" "+cf.verify(bytes));
        return bytes;
    }

    static void put(JarOutputStream out, String name, byte[] data) throws Exception {
        JarEntry entry = new JarEntry(name);
        entry.setTimeLocal(java.time.LocalDateTime.of(2026,12,29,0,0));
        out.putNextEntry(entry);
        out.write(data);
        out.closeEntry();
    }

    public static void main(String[] args) throws Exception {
        try (var in = new JarFile(args[0]); var out = new JarOutputStream(Files.newOutputStream(Path.of(args[1])))) {
            for (var e : Collections.list(in.entries())) {
                byte[] data = in.getInputStream(e).readAllBytes();
                String name = e.getName();
                if (name.equals("animalbreeding/AnimalBreeding.class")) data = patch(data);
                if (name.equals("resources/plugin.yml")) {
                    data = new String(data, StandardCharsets.UTF_8)
                        .replace("gh12 -", "gh13 - skip idle nameplates, 6s periodic refresh,")
                        .getBytes(StandardCharsets.UTF_8);
                }
                put(out, name, data);
            }
            String extra = "animalbreeding/NameplateRefresh.class";
            put(out, extra, Files.readAllBytes(Path.of(args[2], extra)));
        }
        System.out.println("Verified hooks " + edits);
    }
}
