import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.jf.dexlib2.DexFileFactory;
import org.jf.dexlib2.Opcode;
import org.jf.dexlib2.Opcodes;
import org.jf.dexlib2.builder.Label;
import org.jf.dexlib2.builder.MutableMethodImplementation;
import org.jf.dexlib2.builder.instruction.BuilderInstruction11x;
import org.jf.dexlib2.builder.instruction.BuilderInstruction21t;
import org.jf.dexlib2.builder.instruction.BuilderInstruction3rc;
import org.jf.dexlib2.iface.ClassDef;
import org.jf.dexlib2.iface.Method;
import org.jf.dexlib2.iface.instruction.Instruction;
import org.jf.dexlib2.iface.instruction.ReferenceInstruction;
import org.jf.dexlib2.iface.reference.MethodReference;
import org.jf.dexlib2.immutable.ImmutableClassDef;
import org.jf.dexlib2.immutable.ImmutableDexFile;
import org.jf.dexlib2.immutable.ImmutableMethod;
import org.jf.dexlib2.immutable.reference.ImmutableMethodReference;

/** Reproduce the two AOSP Wi-Fi keypad hooks in the verified installed Settings APK. */
public final class PatchSettingsWifi {
    private static final String SETTINGS = "Lcom/android/settings/SettingsActivity;";
    private static final String DIALOG = "Lcom/android/settings/wifi/WifiDialog;";
    private static final String HELPER = "Lcom/android/settings/wifi/WifiKeypadNavigation";
    private static final String KEY = "Landroid/view/KeyEvent;";

    public static void main(String[] args) throws Exception {
        Opcodes api = Opcodes.forApi(27);
        List<ClassDef> classes = new ArrayList<>();
        int hooks = 0;
        for (ClassDef cls : DexFileFactory.loadDexFile(new File(args[0]), api).getClasses()) {
            boolean activity = SETTINGS.equals(cls.getType());
            if (!activity && !DIALOG.equals(cls.getType())) {
                if (cls.getType().startsWith(HELPER)) throw new IllegalStateException("Already patched");
                classes.add(cls);
                continue;
            }
            String name = activity ? "dispatchKeyEvent" : "onCreate";
            String parameter = activity ? KEY : "Landroid/os/Bundle;";
            List<Method> methods = new ArrayList<>();
            for (Method method : cls.getMethods()) {
                if (name.equals(method.getName()) && method.getParameterTypes().size() == 1
                        && parameter.contentEquals(method.getParameterTypes().get(0))) {
                    methods.add(hook(cls, method, activity));
                    hooks++;
                } else {
                    methods.add(method);
                }
            }
            classes.add(new ImmutableClassDef(cls.getType(), cls.getAccessFlags(),
                    cls.getSuperclass(), cls.getInterfaces(), cls.getSourceFile(),
                    cls.getAnnotations(), cls.getFields(), methods));
        }
        if (hooks != 2) throw new IllegalStateException("Missing Settings Wi-Fi hook");
        for (ClassDef cls : DexFileFactory.loadDexFile(new File(args[1]), api).getClasses()) {
            if (cls.getType().startsWith(HELPER)) classes.add(cls);
        }
        DexFileFactory.writeDexFile(args[2], new ImmutableDexFile(api, classes));
    }

    private static Method hook(ClassDef cls, Method method, boolean activity) {
        MutableMethodImplementation body = new MutableMethodImplementation(method.getImplementation());
        int self = body.getRegisterCount() - 2;
        if (self < 1) throw new IllegalStateException("Expected a local register");
        if (activity) {
            ImmutableMethodReference probe = new ImmutableMethodReference(HELPER + ";", "useNativeList",
                    Arrays.asList("Landroid/app/Activity;", KEY), "Z");
            ImmutableMethodReference parent = new ImmutableMethodReference(cls.getSuperclass(),
                    method.getName(), Arrays.asList(KEY), "Z");
            Label fallback = body.newLabelForIndex(0);
            body.addInstruction(0, new BuilderInstruction3rc(Opcode.INVOKE_STATIC_RANGE, self, 2, probe));
            body.addInstruction(1, new BuilderInstruction11x(Opcode.MOVE_RESULT, 0));
            body.addInstruction(2, new BuilderInstruction21t(Opcode.IF_EQZ, 0, fallback));
            body.addInstruction(3, new BuilderInstruction3rc(Opcode.INVOKE_SUPER_RANGE, self, 2, parent));
            body.addInstruction(4, new BuilderInstruction11x(Opcode.MOVE_RESULT, 0));
            body.addInstruction(5, new BuilderInstruction11x(Opcode.RETURN, 0));
        } else {
            int afterCreate = -1;
            List<? extends Instruction> code = body.getInstructions();
            for (int i = 0; i < code.size(); i++) {
                Instruction instruction = code.get(i);
                if ((instruction.getOpcode() == Opcode.INVOKE_SUPER
                        || instruction.getOpcode() == Opcode.INVOKE_SUPER_RANGE)
                        && "onCreate".equals(((MethodReference)
                        ((ReferenceInstruction) instruction).getReference()).getName())) {
                    afterCreate = i + 1;
                    break;
                }
            }
            if (afterCreate < 0) throw new IllegalStateException("Missing WifiDialog super.onCreate");
            ImmutableMethodReference attach = new ImmutableMethodReference(HELPER + ";", "attach",
                    Arrays.asList("Landroid/app/AlertDialog;"), "V");
            body.addInstruction(afterCreate, new BuilderInstruction3rc(Opcode.INVOKE_STATIC_RANGE, self, 1, attach));
        }
        return new ImmutableMethod(method.getDefiningClass(), method.getName(), method.getParameters(),
                method.getReturnType(), method.getAccessFlags(), method.getAnnotations(),
                method.getHiddenApiRestrictions(), body);
    }
}
