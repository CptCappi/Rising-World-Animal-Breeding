import java.nio.file.*;
import java.util.jar.*;
import java.lang.classfile.*;
import java.lang.classfile.instruction.*;
import java.lang.constant.*;
class Patch {
    static final ClassDesc helper=ClassDesc.of("animalbreeding.HavenScan");
    static final String npc="Lnet/risingworld/api/objects/Npc;";
    static int edits;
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
                    if(!cf.verify(data).isEmpty())throw new AssertionError(cf.verify(data));
                }
                out.putNextEntry(new JarEntry(e));out.write(data);out.closeEntry();
            }
            out.putNextEntry(new JarEntry("animalbreeding/HavenScan.class"));
            Files.copy(Path.of("animalbreeding/HavenScan.class"),out);out.closeEntry();
        }
        if(edits!=4)throw new AssertionError(edits);
    }
}
