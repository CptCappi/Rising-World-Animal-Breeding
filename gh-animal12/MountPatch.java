import java.lang.classfile.*;
import java.lang.classfile.instruction.*;
import java.lang.constant.*;
import java.nio.file.*;
import java.util.*;
import java.util.jar.*;

class MountPatch {
 static final ClassDesc helper=ClassDesc.of("animalbreeding.MountNames");
 static final String npc="Lnet/risingworld/api/objects/Npc;";
 static final Map<String,Integer> edits=new TreeMap<>();
 static void change(String name){edits.merge(name,1,Integer::sum);}
 static byte[] patch(ClassFile cf,byte[] bytes){
  var model=cf.parse(bytes);
  for(String name:List.of("claimAnimal","syncAllNameplates","nameAnimalApply","displayName","transferOwnership")){
   bytes=cf.transformClass(model,ClassTransform.transformingMethodBodies(m->m.methodName().equalsString(name),(b,e)->{
    if(e instanceof InvokeInstruction i && i.owner().asInternalName().equals("net/risingworld/api/objects/Npc")){
     if(i.name().equalsString("getName") && (name.equals("syncAllNameplates")||name.equals("claimAnimal"))){
      b.invokestatic(helper,"importName",MethodTypeDesc.ofDescriptor("("+npc+")Ljava/lang/String;"));
      change("read");return;
     }
     if(i.name().equalsString("setName") && !name.equals("transferOwnership")){
      b.invokestatic(helper,"clearName",MethodTypeDesc.ofDescriptor("("+npc+"Ljava/lang/String;)V"));
      change("clear");return;
     }
     if(name.equals("displayName") && i.name().equalsString("getPersistentAttribute")){
      b.invokestatic(helper,"display",MethodTypeDesc.ofDescriptor("("+npc+"Ljava/lang/String;)Ljava/io/Serializable;"));
      change("display");return;
     }
    }
    if(name.equals("transferOwnership") && e instanceof InvokeInstruction i && i.name().equalsString("getUID") && !edits.containsKey("transfer")){
     // Stack holds the source Player. Leave it in place for the original invocation.
     b.aload(1).aload(2).invokestatic(helper,"transferReady",MethodTypeDesc.ofDescriptor("(Lnet/risingworld/api/objects/Player;"+npc+")Z"));
     b.ifThen(Opcode.IFEQ,x->x.pop().return_());
     change("transfer");
    }
    b.with(e);
   }));
   model=cf.parse(bytes);
  }
  if(!edits.equals(Map.of("read",2,"clear",3,"display",1,"transfer",1))||!cf.verify(bytes).isEmpty())
    throw new AssertionError(edits+" "+cf.verify(bytes));
  return bytes;
 }
 public static void main(String[] args)throws Exception{
  try(var in=new JarFile(args[0]);var out=new JarOutputStream(Files.newOutputStream(Path.of(args[1])))){
   for(var e:Collections.list(in.entries())){
    var bytes=in.getInputStream(e).readAllBytes();
    if(e.getName().equals("animalbreeding/AnimalBreeding.class"))bytes=patch(ClassFile.of(),bytes);
    if(e.getName().equals("resources/plugin.yml"))bytes=new String(bytes).replace("gh11 -","gh12 - mount claim compatibility,").getBytes();
    out.putNextEntry(new JarEntry(e.getName()));out.write(bytes);out.closeEntry();
   }
   String extra="animalbreeding/MountNames.class";
   out.putNextEntry(new JarEntry(extra));Files.copy(Path.of(args[2],extra),out);out.closeEntry();
  }
  System.out.println(edits);
 }
}
