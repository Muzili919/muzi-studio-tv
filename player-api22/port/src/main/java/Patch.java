import org.jf.dexlib2.AccessFlags;
import org.jf.dexlib2.DexFileFactory;
import org.jf.dexlib2.Opcode;
import org.jf.dexlib2.Opcodes;
import org.jf.dexlib2.iface.ClassDef;
import org.jf.dexlib2.iface.DexFile;
import org.jf.dexlib2.iface.Method;
import org.jf.dexlib2.iface.instruction.Instruction;
import org.jf.dexlib2.iface.instruction.ReferenceInstruction;
import org.jf.dexlib2.iface.reference.MethodReference;
import org.jf.dexlib2.immutable.ImmutableClassDef;
import org.jf.dexlib2.immutable.ImmutableDexFile;
import org.jf.dexlib2.immutable.ImmutableMethod;
import org.jf.dexlib2.immutable.ImmutableMethodImplementation;
import org.jf.dexlib2.immutable.ImmutableMethodParameter;
import org.jf.dexlib2.immutable.instruction.ImmutableInstruction10x;
import org.jf.dexlib2.immutable.instruction.ImmutableInstruction21s;
import org.jf.dexlib2.immutable.instruction.ImmutableInstruction35c;
import org.jf.dexlib2.immutable.reference.ImmutableMethodReference;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.Adler32;
import java.util.zip.ZipFile;

/**
 * Same-length rename of Java 8 types that API 22 cannot resolve, plus a small extra dex that
 * defines those names. classes.dex is already within a few hundred method ids of the 65536 limit,
 * so the new types cannot be inserted into it.
 *
 * The rename changes string contents. Android 5.1 dexopt rejects a dex whose string or type
 * table is no longer in UTF-16 code-unit order and reports install error -11. After the
 * rename, each touched dex is rewritten so those tables and every index that points at them
 * are sorted again.
 */
public class Patch {
    static final String[][] PAIRS = {
            {"Ljava/util/function/", "Lj$xx/util/function/"},
            {"Ljava/util/stream/", "Lj$xx/util/stream/"},
            {"Ljava/lang/invoke/", "Lj$xx/lang/invoke/"},
            {"Ljava/nio/file/", "Lj$xx/nio/file/"},
            {"Ljava/time/", "Lj$xx/time/"},
            {"Ljava/util/Optional", "Lj$xx/util/Optional"}
    };
    static final Map<String, Stub> stubs = new LinkedHashMap<>();

    static final class Stub {
        final String name;
        boolean iface, klass, asSuper;
        final Map<String, Spec> methods = new LinkedHashMap<>();
        Stub(String name) { this.name = name; }
    }

    static final class Spec {
        final String name, params, ret, kind;
        Spec(String name, String params, String ret, String kind) {
            this.name = name; this.params = params; this.ret = ret; this.kind = kind;
        }
    }

    public static void main(String[] args) throws Exception {
        for (String[] p : PAIRS) if (p[0].length() != p[1].length()) throw new IllegalStateException(p[0]);
        File outDir = new File(args[1]);
        outDir.mkdirs();
        List<String> names = new ArrayList<>();
        Map<String, byte[]> dexes = new LinkedHashMap<>();
        try (ZipFile zip = new ZipFile(args[0])) {
            var entries = zip.entries();
            while (entries.hasMoreElements()) {
                var e = entries.nextElement();
                if (!e.getName().endsWith(".dex")) continue;
                names.add(e.getName());
                dexes.put(e.getName(), zip.getInputStream(e).readAllBytes());
            }
        }
        for (byte[] raw : dexes.values()) collect(load(raw));
        int patchedStrings = 0;
        for (String name : names) {
            byte[] raw = dexes.get(name);
            int changed = patchStrings(raw);
            patchedStrings += changed;
            if (changed > 0) raw = resort(raw);
            verifySorted(raw);
            try (FileOutputStream o = new FileOutputStream(new File(outDir, name))) { o.write(raw); }
        }
        List<ClassDef> extras = buildStubs();
        File extra = new File(outDir, "classes7.dex");
        DexFileFactory.writeDexFile(extra.getPath(), new ImmutableDexFile(Opcodes.forApi(21), extras));
        verifySorted(Files.readAllBytes(extra.toPath()));
        System.out.println("patched strings " + patchedStrings + " stubs " + extras.size());
    }

    static DexFile load(byte[] raw) throws Exception {
        File tmp = File.createTempFile("dex", ".dex");
        try (FileOutputStream o = new FileOutputStream(tmp)) { o.write(raw); }
        DexFile dex = DexFileFactory.loadDexFile(tmp, Opcodes.forApi(26));
        tmp.delete();
        return dex;
    }

    static void collect(DexFile dex) {
        for (ClassDef c : dex.getClasses()) {
            Stub sup = stub(c.getSuperclass());
            if (sup != null) sup.asSuper = true;
            stub(c.getSuperclass());
            for (String i : c.getInterfaces()) stub(i);
            for (var f : c.getFields()) stub(f.getType());
            for (Method m : c.getMethods()) {
                stub(m.getReturnType());
                for (CharSequence p : m.getParameterTypes()) stub(p.toString());
                if (m.getImplementation() == null) continue;
                for (Instruction insn : m.getImplementation().getInstructions()) {
                    if (!(insn instanceof ReferenceInstruction)) continue;
                    Object ref = ((ReferenceInstruction) insn).getReference();
                    if (ref instanceof MethodReference) {
                        MethodReference mr = (MethodReference) ref;
                        Stub s = stub(mr.getDefiningClass());
                        if (s == null) continue;
                        for (CharSequence p : mr.getParameterTypes()) stub(p.toString());
                        stub(mr.getReturnType());
                        String kind = insn.getOpcode().name;
                        if (kind.startsWith("invoke-interface")) s.iface = true;
                        else if (kind.startsWith("invoke-")) s.klass = true;
                        String params = rewrite(join(mr.getParameterTypes()));
                        String ret = rewrite(mr.getReturnType());
                        s.methods.put(kind + " " + mr.getName() + params + ret, new Spec(mr.getName(), params, ret, kind));
                    } else if (ref instanceof org.jf.dexlib2.iface.reference.TypeReference) {
                        stub(((org.jf.dexlib2.iface.reference.TypeReference) ref).getType());
                    } else if (ref instanceof org.jf.dexlib2.iface.reference.FieldReference) {
                        stub(((org.jf.dexlib2.iface.reference.FieldReference) ref).getType());
                    }
                }
            }
        }
    }

    static String join(List<? extends CharSequence> params) {
        StringBuilder b = new StringBuilder();
        for (CharSequence p : params) b.append(p);
        return b.toString();
    }

    static Stub stub(String type) {
        String raw = element(type);
        if (!bad(raw)) return null;
        return stubs.computeIfAbsent(rewrite(raw), Stub::new);
    }

    static boolean bad(String type) {
        if (type == null) return false;
        for (String[] p : PAIRS) if (type.startsWith(p[0])) return true;
        return false;
    }

    static String element(String type) {
        if (type == null) return null;
        int i = 0;
        while (i < type.length() && type.charAt(i) == '[') i++;
        return type.substring(i);
    }

    static String rewrite(String type) {
        if (type == null) return null;
        String out = type;
        for (String[] p : PAIRS) out = out.replace(p[0], p[1]);
        return out;
    }

    static int patchStrings(byte[] dex) {
        int count = u32(dex, 0x38), off = u32(dex, 0x3c), n = 0;
        for (int i = 0; i < count; i++) {
            int pos = u32(dex, off + i * 4);
            int[] u = uleb(dex, pos);
            int start = u[1], end = start;
            while (dex[end] != 0) end++;
            String s = new String(dex, start, end - start, StandardCharsets.ISO_8859_1);
            String r = rewrite(s);
            if (r.equals(s)) continue;
            byte[] nb = r.getBytes(StandardCharsets.ISO_8859_1);
            if (nb.length != end - start) throw new IllegalStateException("length changed: " + s);
            System.arraycopy(nb, 0, dex, start, nb.length);
            n++;
        }
        try {
            MessageDigest sha = MessageDigest.getInstance("SHA-1");
            sha.update(dex, 32, dex.length - 32);
            System.arraycopy(sha.digest(), 0, dex, 12, 20);
        } catch (Exception e) { throw new IllegalStateException(e); }
        Adler32 adler = new Adler32();
        adler.update(dex, 12, dex.length - 12);
        int sum = (int) adler.getValue();
        dex[8] = (byte) sum; dex[9] = (byte) (sum >> 8); dex[10] = (byte) (sum >> 16); dex[11] = (byte) (sum >> 24);
        return n;
    }

    /** Rewrite one dex so string, type, proto, field, method, and class tables match Android 5.1 order. */
    static byte[] resort(byte[] raw) throws Exception {
        File in = File.createTempFile("dexin", ".dex");
        File out = File.createTempFile("dexout", ".dex");
        try {
            try (FileOutputStream o = new FileOutputStream(in)) { o.write(raw); }
            DexFile dex = DexFileFactory.loadDexFile(in, Opcodes.forApi(21));
            DexFileFactory.writeDexFile(out.getPath(), new ImmutableDexFile(Opcodes.forApi(21), dex.getClasses()));
            return Files.readAllBytes(out.toPath());
        } finally {
            in.delete();
            out.delete();
        }
    }

    static void verifySorted(byte[] dex) {
        int strings = u32(dex, 0x38);
        int stringOff = u32(dex, 0x3c);
        int[] units = null;
        for (int i = 0; i < strings; i++) {
            int[] cur = mutf8(dex, u32(dex, stringOff + i * 4));
            if (units != null && compareUnits(units, cur) >= 0) throw new IllegalStateException("string table is not sorted at " + i);
            units = cur;
        }
        int types = u32(dex, 0x40);
        int typeOff = u32(dex, 0x44);
        int[] prevType = null;
        for (int i = 0; i < types; i++) {
            int[] cur = mutf8(dex, u32(dex, stringOff + u32(dex, typeOff + i * 4) * 4));
            if (prevType != null && compareUnits(prevType, cur) >= 0) throw new IllegalStateException("type table is not sorted at " + i);
            prevType = cur;
        }
        if (dex[4] != '0' || dex[5] != '3' || dex[6] != '5') throw new IllegalStateException("dex version is not 035");
    }

    static int[] mutf8(byte[] dex, int pos) {
        int[] len = uleb(dex, pos);
        int start = len[1];
        int end = start;
        while (dex[end] != 0) end++;
        int[] units = new int[end - start];
        int n = 0;
        for (int i = start; i < end; ) {
            int a = dex[i++] & 255;
            if (a < 0x80) units[n++] = a;
            else if (a < 0xE0) units[n++] = ((a & 0x1f) << 6) | (dex[i++] & 0x3f);
            else units[n++] = ((a & 0x0f) << 12) | ((dex[i++] & 0x3f) << 6) | (dex[i++] & 0x3f);
        }
        if (n == units.length) return units;
        int[] trimmed = new int[n];
        System.arraycopy(units, 0, trimmed, 0, n);
        return trimmed;
    }

    static int compareUnits(int[] a, int[] b) {
        int n = Math.min(a.length, b.length);
        for (int i = 0; i < n; i++) if (a[i] != b[i]) return a[i] - b[i];
        return a.length - b.length;
    }

    static List<ClassDef> buildStubs() {
        List<ClassDef> out = new ArrayList<>();
        for (Stub s : stubs.values()) {
            boolean asInterface = s.iface && !s.klass && !s.asSuper;
            int flags = AccessFlags.PUBLIC.getValue() | (asInterface ? AccessFlags.INTERFACE.getValue() | AccessFlags.ABSTRACT.getValue() : 0);
            List<Method> methods = new ArrayList<>();
            if (!asInterface) methods.add(constructor(s.name));
            for (Spec spec : s.methods.values()) {
                if (spec.name.equals("<init>") || spec.name.equals("<clinit>")) continue;
                boolean stat = spec.kind.equals("invoke-static");
                if (asInterface && stat) continue;
                List<ImmutableMethodParameter> params = new ArrayList<>();
                for (String p : split(spec.params)) params.add(new ImmutableMethodParameter(p, Collections.emptySet(), null));
                int mf = AccessFlags.PUBLIC.getValue() | (stat ? AccessFlags.STATIC.getValue() : 0) | (asInterface ? AccessFlags.ABSTRACT.getValue() : 0);
                int words = stat ? 0 : 1;
                for (String p : split(spec.params)) words += (p.equals("J") || p.equals("D")) ? 2 : 1;
                methods.add(new ImmutableMethod(s.name, spec.name, params, spec.ret, mf, null, null,
                        asInterface ? null : body(spec.ret, words)));
            }
            out.add(new ImmutableClassDef(s.name, flags, "Ljava/lang/Object;", List.of(), null, null, List.of(), methods));
        }
        return out;
    }

    static ImmutableMethod constructor(String type) {
        return new ImmutableMethod(type, "<init>", List.of(), "V",
                AccessFlags.PUBLIC.getValue() | AccessFlags.CONSTRUCTOR.getValue(), null, null,
                new ImmutableMethodImplementation(1, List.of(
                        new ImmutableInstruction35c(Opcode.INVOKE_DIRECT, 1, 0, 0, 0, 0, 0,
                                new ImmutableMethodReference("Ljava/lang/Object;", "<init>", List.of(), "V")),
                        new ImmutableInstruction10x(Opcode.RETURN_VOID)), null, null));
    }

    static ImmutableMethodImplementation body(String ret, int words) {
        if (ret.equals("V")) return new ImmutableMethodImplementation(Math.max(words, 1), List.of(new ImmutableInstruction10x(Opcode.RETURN_VOID)), null, null);
        int extra = (ret.equals("J") || ret.equals("D")) ? 2 : 1;
        int v = words;
        Opcode retOp = (ret.equals("J") || ret.equals("D")) ? Opcode.RETURN_WIDE : (ret.startsWith("L") || ret.startsWith("[")) ? Opcode.RETURN_OBJECT : Opcode.RETURN;
        return new ImmutableMethodImplementation(words + extra, List.of(
                new ImmutableInstruction21s(Opcode.CONST_16, v, 0),
                new org.jf.dexlib2.immutable.instruction.ImmutableInstruction11x(retOp, v)), null, null);
    }

    static List<String> split(String proto) {
        List<String> out = new ArrayList<>();
        for (int i = 0; i < proto.length();) {
            int start = i;
            while (proto.charAt(i) == '[') i++;
            if (proto.charAt(i) == 'L') i = proto.indexOf(';', i) + 1;
            else i++;
            out.add(proto.substring(start, i));
        }
        return out;
    }

    static int u32(byte[] d, int o) { return (d[o] & 255) | ((d[o + 1] & 255) << 8) | ((d[o + 2] & 255) << 16) | ((d[o + 3] & 255) << 24); }
    static int[] uleb(byte[] d, int o) {
        int r = 0, s = 0;
        while (true) {
            int x = d[o++] & 255;
            r |= (x & 0x7f) << s;
            if (x < 128) return new int[]{r, o};
            s += 7;
        }
    }
}
