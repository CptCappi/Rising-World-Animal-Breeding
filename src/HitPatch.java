import java.lang.classfile.*;
import java.lang.classfile.instruction.*;
import java.lang.constant.*;
import java.nio.file.*;
import java.util.jar.*;
class HitPatch {
 static int edits;
 public static void main(String[] args)throws Exception{
  var cf=ClassFile.of();
  var link=ClassDesc.of("animalbreeding.HitLink");
  var player=ClassDesc.of("net.risingworld.api.objects.Player");
  try(var in=new JarFile("AnimalBreeding.jar");var out=new JarOutputStream(Files.newOutputStream(Path.of("AnimalBreeding-gh9.jar")))){
   for(var e:java.util.Collections.list(in.entries())){
    var bytes=in.getInputStream(e).readAllBytes();
    if(e.getName().equals("animalbreeding/AnimalProtectionFeature.class")){
     bytes=cf.transformClass(cf.parse(bytes),ClassTransform.transformingMethodBodies(m->m.methodName().equalsString("handleHit"),new CodeTransform(){public void accept(CodeBuilder b,CodeElement e){b.with(e);} public void atStart(CodeBuilder b){
      b.aload(1).invokestatic(link,"begin",MethodTypeDesc.of(ConstantDescs.CD_void,ClassDesc.of("net.risingworld.api.events.player.PlayerHitNpcEvent"))); edits++;
     }}));
     bytes=cf.transformClass(cf.parse(bytes),ClassTransform.transformingMethodBodies(m->m.methodName().equalsString("handleDamage"),(b,x)->{
      b.with(x);
      if(x instanceof InvokeInstruction i && i.name().equalsString("recentAttacker")){
       b.aload(1).invokestatic(link,"resolve",MethodTypeDesc.of(player,player,ClassDesc.of("net.risingworld.api.events.npc.NpcDamageEvent"))); edits++;
      }
     }));
     if(!cf.verify(bytes).isEmpty())throw new AssertionError(cf.verify(bytes));
    }
    out.putNextEntry(new JarEntry(e.getName()));out.write(bytes);out.closeEntry();
   }
   if(edits!=2)throw new AssertionError();
   out.putNextEntry(new JarEntry("animalbreeding/HitLink.class"));Files.copy(Path.of("gh9/animalbreeding/HitLink.class"),out);
  }
 }
}
