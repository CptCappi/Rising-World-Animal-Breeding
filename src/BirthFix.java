import java.lang.classfile.*;
import java.lang.constant.*;
import java.lang.reflect.Method;
import java.nio.file.*;
import java.util.zip.*;
import java.security.MessageDigest;
import java.util.HexFormat;
import static java.lang.constant.ConstantDescs.*;

public class BirthFix {
    static final String target="animalbreeding/PregnancyBirthFeature.class";
    static byte[] patch(byte[] original) {
        ClassFile cf=ClassFile.of();
        int[] count={0};
        byte[] bytes=cf.transformClass(cf.parse(original),ClassTransform.transformingMethods(
            m->m.methodName().equalsString("findSpawnNpc") && m.methodType().equalsString("(Ljava/lang/Class;)Ljava/lang/reflect/Method;"),
            (b,e)->{
                if(!(e instanceof CodeModel)){b.with(e);return;}
                count[0]++;
                b.withCode(c->c.aload(0).ldc("spawnNpc").iconst_4().anewarray(CD_Class)
                    .dup().iconst_0().getstatic(CD_Short,"TYPE",CD_Class).aastore()
                    .dup().iconst_1().getstatic(CD_Integer,"TYPE",CD_Class).aastore()
                    .dup().iconst_2().ldc(ClassDesc.of("net.risingworld.api.utils.Vector3f")).aastore()
                    .dup().iconst_3().ldc(ClassDesc.of("net.risingworld.api.utils.Quaternion")).aastore()
                    .invokevirtual(CD_Class,"getMethod",MethodTypeDesc.of(ClassDesc.of("java.lang.reflect.Method"),CD_String,CD_Class.arrayType()))
                    .areturn());
            }));
        if(count[0]!=1 || !cf.verify(bytes).isEmpty())throw new IllegalStateException("Invalid transform");
        int[] calls={0};
        var helper=ClassDesc.of("animalbreeding.HavenBirth");
        CodeTransform transform=new CodeTransform(){
            public void atStart(CodeBuilder b){
                Label proceed=b.newLabel();
                b.aload(1).invokestatic(helper,"pending",MethodTypeDesc.of(CD_boolean,CD_Object)).ifeq(proceed).return_().labelBinding(proceed);
            }
            public void accept(CodeBuilder b,CodeElement e){
                if(e instanceof java.lang.classfile.instruction.InvokeInstruction call &&
                   call.owner().asInternalName().equals("java/lang/reflect/Method") && call.name().equalsString("invoke") && ++calls[0]==2){
                    b.aload(1).invokestatic(helper,"spawn",MethodTypeDesc.of(CD_Object,ClassDesc.of("java.lang.reflect.Method"),CD_Object,CD_Object.arrayType(),CD_Object));
                }else b.with(e);
            }
        };
        byte[] result=cf.transformClass(cf.parse(bytes),ClassTransform.transformingMethods(m->m.methodName().equalsString("check"),MethodTransform.transformingCode(transform)));
        if(calls[0]!=2 || !cf.verify(result).isEmpty())throw new IllegalStateException("Invalid spawn patch");
        return result;
    }
    public static void main(String[] a)throws Exception{
        Path src=Path.of(a[0]),out=Path.of(a[1]);
        if(!HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(src))).equals("3b9f039d91ac663ef076060b64b48d7bff62c63defb6e77ee9f19149d17160df"))throw new IllegalArgumentException("Unknown source");
        try(ZipFile in=new ZipFile(src.toFile());ZipOutputStream z=new ZipOutputStream(Files.newOutputStream(out))){
            if(in.getEntry(target)==null)throw new IllegalStateException();
            for(var item:in.stream().toList()){
                var dest=new ZipEntry(item.getName());dest.setTime(item.getTime());z.putNextEntry(dest);
                try(var stream=in.getInputStream(item)){
                    if(item.getName().equals(target))z.write(patch(stream.readAllBytes()));else stream.transferTo(z);
                }
                z.closeEntry();
            }
            z.putNextEntry(new ZipEntry("animalbreeding/HavenBirth.class"));
            z.write(Files.readAllBytes(Path.of("animalbreeding/HavenBirth.class")));
            z.closeEntry();
        }
        try(ZipFile in=new ZipFile(src.toFile());ZipFile z=new ZipFile(out.toFile())){
            if(in.size()+1!=z.size())throw new IllegalStateException();
            for(var item:in.stream().toList()){
                try(var x=in.getInputStream(item);var y=z.getInputStream(z.getEntry(item.getName()))){
                    if(java.util.Arrays.equals(x.readAllBytes(),y.readAllBytes())==item.getName().equals(target))throw new IllegalStateException(item.getName());
                }
            }
            System.out.println("Verified "+z.size()+" entries. Only "+target+" changed plus HavenBirth helper.");
        }
    }
}

