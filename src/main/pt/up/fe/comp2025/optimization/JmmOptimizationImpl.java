package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;
import pt.up.fe.comp.jmm.ollir.JmmOptimization;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp2025.CompilerConfig;

import java.util.Collections;

public class JmmOptimizationImpl implements JmmOptimization {

    @Override
    public OllirResult toOllir(JmmSemanticsResult semanticsResult) {

        // Create visitor that will generate the OLLIR code
        var visitor = new OllirGeneratorVisitor(semanticsResult.getSymbolTable());

        // Visit the AST and obtain OLLIR code
        var ollirCode = visitor.visit(semanticsResult.getRootNode());

        System.out.println("\nOLLIR:\n\n" + ollirCode);

        return new OllirResult(semanticsResult, ollirCode, Collections.emptyList());
    }

    @Override
    public JmmSemanticsResult optimize(JmmSemanticsResult semanticsResult) {
        if(CompilerConfig.getOptimize(semanticsResult.getConfig())) {

            ConstantFolding constantFolding = new ConstantFolding();
            ConstantPropagation constantPropagation = new ConstantPropagation();

            do{
                constantFolding.setChange(false);
                constantPropagation.setChange(false);
                constantFolding.visit(semanticsResult.getRootNode());
                constantPropagation.visit(semanticsResult.getRootNode());

            }while(constantFolding.getChange() || constantPropagation.getChange() );
        }

        return semanticsResult;
    }

    @Override
    public OllirResult optimize(OllirResult ollirResult) {

        var compilerConfig = CompilerConfig.getRegisterAllocation(ollirResult.getConfig());

        if(compilerConfig == -1) {
            return ollirResult;
        }else{
            RegisterAllocator registerAllocator = new RegisterAllocator(ollirResult, compilerConfig); //Hardcoded for now
            registerAllocator.allocateRegisters();
        }

        return ollirResult;
    }


}
