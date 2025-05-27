package pt.up.fe.comp2025.backend;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.type.*;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.specs.util.SpecsCheck;
import pt.up.fe.specs.util.exceptions.NotImplementedException;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class JasminUtils {

    private final OllirResult ollirResult;

    private int currentBinaryCounter;

    private int stackCounter = 0;
    private int maxStackCounter = 0;

    public JasminUtils(OllirResult ollirResult) {
        // Can be useful to have if you expand this class with more methods
        this.ollirResult = ollirResult;
        this.currentBinaryCounter = 0;
    }


    public String getModifier(AccessModifier accessModifier) {
        return accessModifier != AccessModifier.DEFAULT ?
                accessModifier.name().toLowerCase() + " " :
                "";
    }

    public String toJasminType(String typeName) {

        // Check if the type is a object reference if it is we might need to send the the path to the import
        if(typeName.contains("(") && typeName.endsWith(")")){
            int start = typeName.indexOf('(');
            int end = typeName.lastIndexOf(')');

            String importName = typeName.substring(start + 1, end);

            for(var importEntry : ollirResult.getOllirClass().getImports()){
                if(importEntry.endsWith(importName)){
                    return "L" + importEntry.replace('.', '/') + ";";
                }
            }

            return importName;
        }

        return switch (typeName) {
            case "INT32" -> "I";
            case "INT32[]" -> "[I";
            case "STRING" -> "Ljava/lang/String;";
            case "STRING[]" -> "[Ljava/lang/String;";
            case "BOOLEAN" -> "Z";
            case "VOID" -> "V";
            default -> typeName;
        };
    }

    public int getLimitLocals(Method method){
        int max = 0;

        for(var variable : method.getVarTable().values()){
            if(max < variable.getVirtualReg()){
                max = variable.getVirtualReg();
            }
        }

        return max + 1; // +1 because the locals are 0-indexed
    }

    public void updateStack(String instruction) {
        int effect = getStackEffect(instruction);
        stackCounter += effect;
        if (stackCounter > maxStackCounter) {
            maxStackCounter = stackCounter;
        }
    }


    public void resetStackCounter() {
        this.maxStackCounter = 0;
        this.stackCounter = 0;
    }

    public static int getStackIncrement(String opcode) {
        String[] pushPrefixes = {
                "iconst_", "bipush", "sipush", "ldc",
                "iload", "aload",
                "getstatic", "getfield",
                "aaload", "iaload",
                "new", "newarray",
        };

        for (String prefix : pushPrefixes) {
            if (opcode.startsWith(prefix)) {
                return 1;
            }
        }

        return 0;
    }

    public static int getStackDecrement(String opcode) {
        String[] popPrefixes = {
                "istore", "astore",
                "iadd", "isub", "imul", "idiv", "irem", "ineg",
                "pop", "pop2", "swap", "putfield", "putstatic",
                "iinc"
        };

        for (String prefix : popPrefixes) {
            if (opcode.startsWith(prefix)) {
                return -1;
            }
        }

        return 0;
    }

    public String getStoreInstruction(String typeName, int registerIndex) {
        return switch (typeName) {
            case "INT32", "BOOLEAN" -> registerIndex < 4 ? "istore_" : "istore ";
            default -> registerIndex < 4 ? "astore_" : "astore ";
        };
    }

    public String getLoadInstruction(String typeName, int registerIndex) {
        return switch (typeName) {
            case "INT32", "BOOLEAN" -> registerIndex < 4 ? "iload_" : "iload ";
            default -> registerIndex < 4 ? "aload_" : "aload ";
        };
    }

    public String getFullImportName(String variableName){
        for(var importEntry : ollirResult.getOllirClass().getImports()){
            if(importEntry.endsWith(variableName)){
                return importEntry.replace('.', '/');
            }
        }

        return variableName;
    }

    public int getCurrentBinaryCounter(){
        return currentBinaryCounter++;
    }

    public String getTextObjectRef(String objectRef) {
        int start = objectRef.indexOf('(');
        int end = objectRef.lastIndexOf(')');

        return objectRef.substring(start + 1, end);
    }

    public int getMaxStackCounter(){
        return maxStackCounter;
    }

    public int getStackEffect(String instruction) {
        // Simplify to first token
        String[] parts = instruction.trim().split("\\s+");
        if (parts.length == 0) return 0;

        String opcode = parts[0];

        // Check known effects
        switch (opcode) {
            case "iconst_0":
            case "iconst_1":
            case "iconst_2":
            case "iconst_3":
            case "iconst_4":
            case "iconst_5":
            case "bipush":
            case "iload":
            case "iload_0":
            case "iload_1":
            case "iload_2":
            case "iload_3":
            case "aload_0":
            case "aload_1":
            case "aload_2":
            case "aload_3":
            case "aload":
                return 1;

            case "istore":
            case "istore_0":
            case "istore_1":
            case "istore_2":
            case "istore_3":
            case "astore":
            case "astore_0":
            case "astore_1":
            case "astore_2":
            case "astore_3":
            case "pop":
                return -1;
            case "if_icmplt":
                return -2;

            case "iadd":
            case "isub":
            case "imul":
            case "idiv":
                return -1;

            case "iastore":
                return -3; // Pops arrayref, index, value

            case "iaload":
            case "ixor":
            case "ifne":
                return -1; // Pops arrayref, index → pushes value

            case "dup":
            case "new":
                return 1;

            case "iinc":
            case "goto":
            case "arraylength":
            case "newarray":
            case "swap":
                return 0;

            case "invokestatic":
                return handleInvoke(parts, false);// Handle with descriptor

            case "invokenonvirtual":
            case "invokevirtual":
                return handleInvoke(parts, true);
            case "return":
                return 0;

            case "ireturn":
            case "areturn":
                return -1;

            default:
                System.out.println("Warning: Unknown opcode: " + opcode);
                return 0; // fallback
        }
    }


    private int handleInvoke(String[] parts, boolean includeThis) {
        if (parts.length < 2) return 0;

        String descriptor = parts[1]; // e.g., MyClass/myMethod(II)I
        int args = 0;
        int ret = 0;

        String sig = descriptor.substring(descriptor.indexOf('(') + 1, descriptor.indexOf(')'));
        for (int i = 0; i < sig.length(); i++) {
            char ch = sig.charAt(i);
            if (ch == 'I' || ch == 'Z' || ch == 'B' || ch == 'C' || ch == 'S' || ch == 'F') {
                args += 1;
            } else if (ch == 'J' || ch == 'D') {
                args += 2;
            } else if (ch == 'L') {
                args += 1;
                while (sig.charAt(i) != ';') i++;
            } else if (ch == '[') {
                args += 1;
                while (sig.charAt(i) == '[') i++;
                if (sig.charAt(i) == 'L') {
                    while (sig.charAt(i) != ';') i++;
                }
            }
        }

        String retType = descriptor.substring(descriptor.indexOf(')') + 1);
        if (retType.equals("V")) {
            ret = 0;
        } else if (retType.equals("J") || retType.equals("D")) {
            ret = 2;
        } else {
            ret = 1;
        }

        return -args - (includeThis ? 1 : 0) + ret;
    }




}
