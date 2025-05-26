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

    public void updateStack(String instructions) {
        // Split by lines (in case you passed a multi-line string)
        String[] lines = instructions.split("\\r?\\n");

        for (String line : lines) {
            line = line.trim();

            if (line.isEmpty()) continue;

            // Split line into opcode + possible arguments
            String[] tokens = line.split("\\s+");
            String opcode = tokens[0];  // The instruction name

            //Verify if there is an increment in the stack
            int stackEffect = getStackIncrement(opcode);

            //If the instruction does not cause an increment on the stack, check if it causes a decrement
            if (stackEffect == 0) {
                stackEffect = getStackDecrement(opcode);
            }

            stackCounter += stackEffect;
            maxStackCounter = Math.max(maxStackCounter, stackCounter);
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

}
