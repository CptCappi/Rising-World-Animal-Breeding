import java.lang.classfile.*;
import java.lang.constant.*;
import java.nio.file.*;
import java.util.jar.*;
class CarryPatch {
 static int edits;
 public static void main(String[] args)throws Exception{
  var cf=ClassFile.of();
  var player=ClassDesc.of("net.risingworld.api.objects.Player");
  var npc=ClassDesc.of("net.risingworld.api.objects.Npc");
  try(var in=new JarFile("AnimalBreeding-gh9.jar");var out=new JarOutputStream(Files.newOutputStream(Path.of("AnimalBreeding-gh10.jar")))){
   for(var e:java.util.Collections.list(in.entries())){
    var bytes=in.getInputStream(e).readAllBytes();
    if(e.getName().equals("animalbreeding/ChickenCarryFeature.class")){
     bytes=cf.transformClass(cf.parse(bytes),ClassTransform.transformingMethodBodies(m->m.methodName().equalsString("beginCarry")
        && m.methodTypeSymbol().equals(MethodTypeDesc.of(ConstantDescs.CD_void,player,npc)),new CodeTransform(){
       public void accept(CodeBuilder b,CodeElement e){b.with(e);}
       public void atStart(CodeBuilder b){
        b.aload(1).aload(2).invokestatic(ClassDesc.of("animalbreeding.CarryGuard"),"allow",
            MethodTypeDesc.of(ConstantDescs.CD_boolean,player,npc)).ifThen(Opcode.IFEQ,x->x.return_());
        edits++;
       }
     }));
     if(!cf.verify(bytes).isEmpty())throw new AssertionError(cf.verify(bytes));
    }
    out.putNextEntry(new JarEntry(e.getName()));out.write(bytes);out.closeEntry();
   }
   if(edits!=1)throw new AssertionError();
   out.putNextEntry(new JarEntry("animalbreeding/CarryGuard.class"));Files.copy(Path.of("gh10/animalbreeding/CarryGuard.class"),out);
  }
 }
}
