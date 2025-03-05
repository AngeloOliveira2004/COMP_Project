package pt.up.fe.comp.extratests;

import org.junit.Test;
import pt.up.fe.comp.TestUtils;

public class ExtraGrammarTest {

    private static final String IMPORT = "importDecl";
    private static final String MAIN_METHOD = "methodDecl";
    private static final String INSTANCE_METHOD = "methodDecl";
    private static final String STATEMENT = "stmt";
    private static final String EXPRESSION = "expr";
    private static final String VARIABLE = "varDecl";

    @Test
    public void testClassWithFieldsAndMethod() {
        TestUtils.parseVerbose("class Foo { int a; boolean b; int[] arr; void bar() {} }");
    }

    @Test
    public void testMethodReturningObject() {
        TestUtils.parseVerbose("class Foo { Bar method() { return new Bar(); } }");
    }

    @Test
    public void testNestedIfElse() {
        TestUtils.parseVerbose("if(a) { if(b) { x = 1; } else { x = 2; } } else { x = 3; }", STATEMENT);
    }

    @Test
    public void testWhileLoopWithAssignment() {
        TestUtils.parseVerbose("while(a < 10) { a = a + 1; }", STATEMENT);
    }

    @Test
    public void testBooleanExpressionWithNegation() {
        TestUtils.parseVerbose("!(a && b) || (c < d)", EXPRESSION);
    }

    @Test
    public void testArrayCreationAndAccess() {
        TestUtils.parseVerbose("int[] arr = new int[10]; arr[0] = 5;", STATEMENT);
    }

    @Test
    public void testMethodCallWithExpressions() {
        TestUtils.parseVerbose("foo(a + 10, !b, new Bar())", EXPRESSION);
    }

    @Test
    public void testNewObjectInstantiation() {
        TestUtils.parseVerbose("new Foo()", EXPRESSION);
    }

    @Test
    public void testNewVarName1() {
        TestUtils.parseVerbose("_abcde$fg$$$$", EXPRESSION);
    }

    @Test
    public void testNewVarName2() {TestUtils.parseVerbose("$$a_b_c_defg$", EXPRESSION);}
}
