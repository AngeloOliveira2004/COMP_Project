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

    public int getStackCounter() {
        return stackCounter;
    }

    public void resetStackCounter() {
        this.stackCounter = 0;
    }

    public void pushStackCounter(int increment) {
        this.stackCounter += increment;
    }

    public void popStackCounter(int decrement) {
        this.stackCounter -= decrement;
    }


}
