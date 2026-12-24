import java.nio.file.*;
import java.util.jar.*;
import java.lang.classfile.*;
import java.lang.classfile.instruction.*;
import java.lang.constant.*;
class Patch {
    static final ClassDesc helper=ClassDesc.of("animalbreeding.HavenScan");
    static final String npc="Lnet/risingworld/api/objects/Npc;";
    static int edits;
    static final ClassDesc herd=ClassDesc.of("animalbreeding.Herd");
    static final ClassDesc horseMenu=ClassDesc.of("animalbreeding.HorseMenu");
    static final MethodTypeDesc stringFn=MethodTypeDesc.ofDescriptor("(Ljava/lang/String;)Ljava/lang/String;");
    static int hooks;
    static byte[] herdPatch(ClassFile cf,byte[] data){
        return cf.transformClass(cf.parse(data),ClassTransform.transformingMethods(m->m.code().isPresent(),(mb,element)->{
            if(!(element instanceof CodeModel code)){mb.with(element);return;}
            String method=code.parent().orElseThrow().methodName().stringValue();
            mb.transformCode(code,(b,x)->{
                // Distance and the mating delay share the same upstream float constant.
                if(method.equals("qualifyingMates") && x instanceof ConstantInstruction c && Float.valueOf(6f).equals(c.constantValue())){
                    b.ldc(40f);hooks++;return;
                }
                if(method.equals("showBreedMenu") && x instanceof ConstantInstruction c &&
                    "No qualifying animals within 6 meters".equals(c.constantValue())){
                    b.ldc("No qualifying animals within 40 meters");hooks++;return;
                }
                if(method.equals("onDisable") && x instanceof ReturnInstruction){
                    b.invokestatic(ClassDesc.of("animalbreeding.Dairy"),"stop",MethodTypeDesc.ofDescriptor("()V"));
                    b.invokestatic(horseMenu,"stop",MethodTypeDesc.ofDescriptor("()V"));hooks++;
                }
                if(method.equals("onEnable") && x instanceof ReturnInstruction){
                    b.aload(0).invokestatic(herd,"install",MethodTypeDesc.ofDescriptor("(Lnet/risingworld/api/Plugin;)V"));
                    b.aload(0).invokestatic(horseMenu,"install",MethodTypeDesc.ofDescriptor("(Lnet/risingworld/api/Plugin;)V"));hooks++;
                }
                if(method.equals("handleBreedingFeedRay")){
                    if(x instanceof ConstantInstruction c && Long.valueOf(6000).equals(c.constantValue())){
                        b.ldc(500L);hooks++;return;
                    }
                    if(x instanceof InvokeInstruction i && i.name().equalsString("sameItemName")){
                        // Upstream has checked ray, ownership, permission, species, cooldown and held item.
                        b.with(x).ifThen(t->t.aload(1).aload(6).aload(12).invokestatic(herd,"feed",
                            MethodTypeDesc.ofDescriptor("(Lnet/risingworld/api/objects/Player;"+npc+"Lnet/risingworld/api/objects/Item;)V")));
                        // Take the existing early exit to avoid a second debit.
                        b.iconst_0();hooks++;return;
                    }
                }
                b.with(x);
                if(x instanceof InvokeInstruction i){
                    if(i.name().equalsString("normalizeItemName") && (method.equals("isAnyBreedingFood") || method.equals("isCorrectBreedingFood"))){
                        b.invokestatic(herd,"food",stringFn);hooks++;
                    }
                    if(i.name().equalsString("toLowerCase") && java.util.Set.of("isFemale","eligibleAdult","sameBreedingFamily","isCorrectBreedingFood").contains(method)){
                        b.invokestatic(herd,"species",stringFn);hooks++;
                    }
                }
                if(method.equals("displayName") && x instanceof FieldInstruction f && f.name().equalsString("name") && f.opcode()==Opcode.GETFIELD){
                    b.invokestatic(herd,"label",stringFn);hooks++;
                }
            });
        }));
    }
    static byte[] horseInteractionPatch(ClassFile cf, byte[] data) {
        return cf.transformClass(cf.parse(data), ClassTransform.transformingMethods(
                m -> m.methodName().equalsString("onNpcInteraction"), (method, element) -> {
                    if (!(element instanceof CodeModel code)) {
                        method.with(element);
                        return;
                    }
                    method.withCode(b -> {
                        b.aload(1).invokestatic(horseMenu, "allowNativeInteraction", MethodTypeDesc.ofDescriptor(
                                "(Ljava/lang/Object;)Z"));
                        b.ifThen(branch -> branch.return_());
                        for (CodeElement instruction : code) b.with(instruction);
                    });
                    hooks++;
                }));
    }
    public static void main(String[] argv)throws Exception {
        var cf=ClassFile.of();
        try(var input=new JarFile("../birth-0945/AnimalBreeding.jar");
            var out=new JarOutputStream(Files.newOutputStream(Path.of("AnimalBreeding.jar")))) {
            for(var e: java.util.Collections.list(input.entries())){
                var name=e.getName();
                byte[] data=input.getInputStream(e).readAllBytes();
                boolean menu=name.equals("animalbreeding/ChickenMenuFeature.class");
                if(menu || name.equals("animalbreeding/AnimalBreeding.class")){
                    data=cf.transformClass(cf.parse(data),ClassTransform.transformingMethodBodies(
                        m->m.methodName().equalsString(menu?"updatePlayer":"updateManagedAnimals"),
                        (b,x)->{
                            if(x instanceof InvokeInstruction i){
                                String call=i.method().name().stringValue();
                                if(!menu && call.equals("scan")){
                                    b.invokestatic(helper,"batch",MethodTypeDesc.ofDescriptor("(Ljava/lang/Object;)["+npc));
                                    edits++; return;
                                }
                                if(call.equals("getAllNpcs")){
                                    if(menu)b.aload(1).invokestatic(helper,"nearby",MethodTypeDesc.ofDescriptor("(Lnet/risingworld/api/objects/Player;)["+npc));
                                    edits++; return;
                                }
                                if(menu && call.equals("isChicken")){
                                    b.invokestatic(helper,"chicken",MethodTypeDesc.ofDescriptor("("+npc+")Z"));
                                    edits++;return;
                                }
                            }
                            b.with(x);
                        }));
                    if(!menu)data=horseInteractionPatch(cf,herdPatch(cf,data));
                    if(!cf.verify(data).isEmpty())throw new AssertionError(cf.verify(data));
                }
                if(name.equals("resources/plugin.yml"))data=new String(data,java.nio.charset.StandardCharsets.UTF_8).replace("Claimed-animal breeding menu plus five-feed species breeding-food requirements.","Gamer's Haven gh8 - reliable crop cutting and horse breeding menu on N.").getBytes(java.nio.charset.StandardCharsets.UTF_8);
                out.putNextEntry(new JarEntry(e));out.write(data);out.closeEntry();
            }
            if(hooks!=18)throw new AssertionError("Unexpected herd hooks "+hooks);
            for(String extra:java.util.List.of("Dairy","MilkStore","MilkStore$Vessel","MilkSurface","MilkSurface$Fit","HorseMenu")){
                String path="animalbreeding/"+extra+".class";
                out.putNextEntry(new JarEntry(path));Files.copy(Path.of(path),out);out.closeEntry();
            }
            out.putNextEntry(new JarEntry("animalbreeding/Herd.class"));
            Files.copy(Path.of("animalbreeding/Herd.class"),out);out.closeEntry();
            out.putNextEntry(new JarEntry("animalbreeding/HavenScan.class"));
            Files.copy(Path.of("animalbreeding/HavenScan.class"),out);out.closeEntry();
        }
        if(edits!=4)throw new AssertionError(edits);
    }
}
