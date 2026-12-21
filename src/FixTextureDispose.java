import java.lang.classfile.ClassFile;
import java.lang.classfile.ClassTransform;
import java.lang.classfile.CodeTransform;
import java.lang.classfile.MethodTransform;
import java.lang.classfile.Opcode;
import java.lang.classfile.instruction.InvokeInstruction;
import java.lang.constant.ClassDesc;
import java.lang.constant.ConstantDescs;
import java.lang.constant.MethodTypeDesc;
import java.nio.file.Files;
import java.nio.file.Path;

public final class FixTextureDispose {
    public static void main(String[] args) throws Exception {
        Path input = Path.of(args[0]);
        ClassFile classFile = ClassFile.of();
        int[] replacements = {0};
        CodeTransform fixDispose = (builder, element) -> {
            if (element instanceof InvokeInstruction call
                    && call.opcode() == Opcode.INVOKEVIRTUAL
                    && call.owner().asInternalName().equals("net/risingworld/api/assets/TextureAsset")
                    && call.name().equalsString("dispose") && call.type().equalsString("()V")) {
                builder.invokevirtual(ClassDesc.of("net.risingworld.api.assets.Asset"), "dispose",
                    MethodTypeDesc.of(ConstantDescs.CD_boolean)).pop();
                replacements[0]++;
            } else {
                builder.with(element);
            }
        };
        byte[] patched = classFile.transformClass(classFile.parse(input),
            ClassTransform.transformingMethods(method -> method.methodName().equalsString("onDisable"),
                MethodTransform.transformingCode(fixDispose)));
        if (replacements[0] != 4) {
            throw new IllegalStateException("Expected four texture cleanup calls, found " + replacements[0]);
        }
        Files.write(input, patched);
    }
}
