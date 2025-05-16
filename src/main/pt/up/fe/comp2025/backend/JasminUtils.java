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

    public JasminUtils(OllirResult ollirResult) {
        // Can be useful to have if you expand this class with more methods
        this.ollirResult = ollirResult;
    }


    public String getModifier(AccessModifier accessModifier) {
        return accessModifier != AccessModifier.DEFAULT ?
                accessModifier.name().toLowerCase() + " " :
                "";
    }

    public String toJasminType(String typeName) {
        return switch (typeName) {
            case "INT32" -> "I";
            case "INT32[]" -> "[I";
            case "STRING" -> "Ljava/lang/String;";
            case "STRING[]" -> "[Ljava/lang/String;";
            case "BOOLEAN" -> "Z";
            case "VOID" -> "V";
            case "Object" -> "Ljava/lang/Object;";
            default -> typeName;
        };
    }

    public int getLimitLocals(Method method){
        Set<Integer> locals = new HashSet<>();
        locals.add(0); // base case for the method

        for(var variable : method.getVarTable().values()){
            locals.add(variable.getVirtualReg());
        }

        return locals.size();
    }
}
