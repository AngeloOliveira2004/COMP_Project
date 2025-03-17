package pt.up.fe.comp.cp1;

import org.junit.Test;
import pt.up.fe.comp.TestUtils;
import pt.up.fe.specs.util.SpecsIo;

public class OurSemanticAnalysisTests {

    @Test
    public void multipleClassImports() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/MultipleClassImports.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void varArgsWrongAccess1() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/VarArgsWrongAccess1.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void varArgsWrongAccess2() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/VarArgsWrongAccess2.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void varArgsWrongOrder() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/VarArgsWrongOrder.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void multipleClassImportsWrongSyntax() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/MultipleClassImportsWrongSyntax.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void varArgsArgAccess1() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/VarArgsArgCorrectAccess1.jmm"));
        TestUtils.noErrors(result);
    }

    //Este tambem revela um erro na gramatica
    @Test
    public void varArgsArgAccess2() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/VarArgsArgCorrectAccess2.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void correctThisInstantiation1() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/CorrectThisInstantiation1.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void correctThisInstantiation2() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/CorrectThisInstantiation2.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void wrongThisInstantiation1() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/WrongThisInstantiation1.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void wrongThisInstantiation2() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/WrongThisInstantiation2.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void nonBooleanExpressionsOnIf() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/NonBooleanExpressionsOnIf.jmm"));
        TestUtils.mustFail(result);
    }

    //Possible gramar test
//    @Test
//    public void booleanExpressionsOnIf1() {
//        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/BooleanExpressionsOnIf1.jmm"));
//        TestUtils.mustFail(result);
//    }

    @Test
    public void booleanExpressionsOnIf2() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/BooleanExpressionsOnIf2.jmm"));
        TestUtils.noErrors(result);
    }

    //Este é mudar a gramática
    @Test
    public void correctInstantiationOrder() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/CorrectInstantiationOrder.jmm"));
        TestUtils.mustFail(result);
    }

}


