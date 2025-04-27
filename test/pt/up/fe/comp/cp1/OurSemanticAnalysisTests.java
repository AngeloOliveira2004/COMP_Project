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
        System.out.println(result.getReports());
    }

    @Test
    public void varArgsWrongAccess2() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/VarArgsWrongAccess2.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    @Test
    public void varArgsWrongOrder() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/VarArgsWrongOrder.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    @Test
    public void multipleClassImportsWrongSyntax() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/MultipleClassImportsWrongSyntax.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    @Test
    public void varArgsArgAccess1() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/VarArgsArgCorrectAccess1.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void correctInstantiation1() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/CorrectInstantiation1.jmm"));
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
        System.out.println(result.getReports());
    }

    @Test
    public void nonBooleanExpressionsOnIf() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/NonBooleanExpressionsOnIf.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }


    @Test
    public void booleanExpressionsOnIf1() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/BooleanExpressionsOnIf1.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void booleanExpressionsOnIf2() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/BooleanExpressionsOnIf2.jmm"));
        TestUtils.mustFail(result);
    }

    //Este é mudar a gramática
    @Test
    public void wrongInstantiationOrder() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/WrongInstantiationOrder.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }


    @Test
    public void nonExistantImportExtends() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/NonExistantImportExtends.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }
    @Test
    public void varArgTest1() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/VarArgTest1.jmm"));
        TestUtils.noErrors(result);
    }
    @Test
    public void varArgTest2() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/VarArgTest2.jmm"));
        TestUtils.noErrors(result);
    }
    @Test
    public void varArgTest3() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/VarArgTest3.jmm"));
        TestUtils.noErrors(result);
    }
    @Test
    public void varArgTest4() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/VarArgTest4.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void varArgTest5() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/VarArgTest5.jmm"));
        TestUtils.noErrors(result);
    }
    @Test
    public void varArgTest6() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/VarArgTest6.jmm"));
        TestUtils.noErrors(result);
    }


    @Test
    public void varArgTest7() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/VarArgTest7.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void varArgTest8() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/VarArgTest8.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void correctIncrement() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/CorrectIncrement.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void varArgTest9() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/VarArgTest9.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void BinaryOpBetweenIntAndClass() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/BinaryOpBetweenIntAndClass.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    @Test
    public void multipleAdittion(){
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/MultipleAdittion.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void noReturn1(){
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/NoReturn1.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    @Test
    public void noReturn2(){
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/NoReturn2.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void ArrayIndexAssignment(){
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/ArrayIndexAssignment.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void ArrayIndexRight1(){
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/ArrayIndexRight1.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void ArrayIndexRight2(){
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/ArrayIndexRight2.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void ArrayIndexWrong1(){
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/ArrayIndexWrong1.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    @Test
    public void ArrayIndexWrong2(){
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/ArrayIndexWrong2.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    @Test
    public void NotAStatement(){
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/NotAStatement.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    @Test
    public void NotAStatement2(){
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/NotAStatement2.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void LengthAsVariable(){
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/LengthAsVariable.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void LessThan(){
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/LessThan.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void BooleanComparison(){
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/BooleanComparison.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void BooleanComparisonWrong(){
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/BooleanComparisonWrong.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    @Test
    public void ValidLogicalAND(){
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/ValidLogicalAND.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void InvalidLogicalOR(){
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/InvalidLogicalOR.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    @Test
    public void ValidIntegerIncrement(){
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/ValidIntegerIncrement.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void InvalidBooleanIncrement(){
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/InvalidBooleanIncrement.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    @Test
    public void ValidIntegerPlusEquals(){
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/ValidIntegerPlusEquals.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void InvalidBooleanMultiplyEquals(){
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/InvalidBooleanMultiplyEquals.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    @Test
    public void LessThanParenthesis(){
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/LessThanParenthesis.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void LessThanMethodComparisonWithImport(){
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/LessThanMethodComparisonWithImport.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    @Test
    public void ValidNotBoolean(){
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/ValidNotBoolean.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void InvalidNotInteger(){
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/InvalidNotInteger.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    @Test
    public void ValidNotOnExpr(){
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/ValidNotOnExpr.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void FieldAccesOnMain1(){
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/OurSemanticAnalysis/FieldAccesOnMain1.jmm"));
        TestUtils.mustFail(result);
    }
}


