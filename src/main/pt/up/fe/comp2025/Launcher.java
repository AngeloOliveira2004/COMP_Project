package pt.up.fe.comp2025;

import pt.up.fe.comp.TestUtils;
import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;
import pt.up.fe.comp.jmm.jasmin.JasminResult;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp.jmm.parser.JmmParserResult;
import pt.up.fe.comp2025.analysis.JmmAnalysisImpl;
import pt.up.fe.comp2025.backend.JasminBackendImpl;
import pt.up.fe.comp2025.optimization.*;
import pt.up.fe.comp2025.parser.JmmParserImpl;
import pt.up.fe.specs.util.SpecsIo;
import pt.up.fe.specs.util.SpecsSystem;

import java.util.Map;

public class Launcher {

    public static void main(String[] args) {
        SpecsSystem.programStandardInit();

        Map<String, String> config = CompilerConfig.parseArgs(args);

        var inputFile = CompilerConfig.getInputFile(config).orElseThrow();
        if (!inputFile.isFile()) {
            throw new RuntimeException("Option '-i' expects a path to an existing input file, got '" + args[0] + "'.");
        }
        String code = SpecsIo.read(inputFile);


        // Parsing stage
        JmmParserImpl parser = new JmmParserImpl();
        JmmParserResult parserResult = parser.parse(code, config);
        TestUtils.noErrors(parserResult.getReports());

        // Print AST
        System.out.println("AST:");
        System.out.println(parserResult.getRootNode().toTree());


        // Semantic Analysis stage
        JmmAnalysisImpl sema = new JmmAnalysisImpl();
        JmmSemanticsResult semanticsResult = sema.semanticAnalysis(parserResult);
        System.out.println(semanticsResult);
        TestUtils.noErrors(semanticsResult.getReports());
        System.out.println(parserResult.getRootNode().toTree());

        // Transform Varargs into Array
        VarargTransformation varargTransformation = new VarargTransformation();
        varargTransformation.visit(semanticsResult.getRootNode(), semanticsResult.getSymbolTable());

        // Transform Extra Expressions into Other Expressions

        CollapseExtraExpressions collapseExtraExpressions = new CollapseExtraExpressions();
        collapseExtraExpressions.visit(semanticsResult.getRootNode());


        // Implementing Optimizations
        System.out.println(semanticsResult.getConfig());

        JmmOptimizationImpl optimize = new JmmOptimizationImpl();

        var optimizeResult = optimize.optimize(semanticsResult);

        System.out.println(optimizeResult.getRootNode().toTree());

        JmmOptimizationImpl ollirGen = new JmmOptimizationImpl();
        OllirResult ollirResult = ollirGen.toOllir(semanticsResult);
        TestUtils.noErrors(ollirResult.getReports());

        //Generate Register Allocation

        ollirResult = optimize.optimize(ollirResult);


        // Code generation stage
        JasminBackendImpl jasminGen = new JasminBackendImpl();
        // JasminResult jasminResult = jasminGen.toJasmin(ollirResult);
        // TestUtils.noErrors(jasminResult.getReports());

        // Print Jasmin code
        // System.out.println(jasminResult.getJasminCode());

    }
}
