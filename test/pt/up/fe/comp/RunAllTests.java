package pt.up.fe.comp;

import org.junit.runner.RunWith;
import org.junit.runners.Suite;
import pt.up.fe.comp.cp1.*;
import pt.up.fe.comp.cp2.OllirTest;
import pt.up.fe.comp.cp2.OptimizationsTest;
import pt.up.fe.comp.cp3.JasminOptimizationsTest;
import pt.up.fe.comp.cp3.JasminTest;

@RunWith(Suite.class)
@Suite.SuiteClasses({
        OurSemanticAnalysisTests.class,
        SemanticAnalysisTest.class,
        SymbolTableTest.class,
        GrammarTest.class,
        OllirTest.class,
        OptimizationsTest.class,
        JasminOptimizationsTest.class,
        JasminTest.class
})
public class RunAllTests {
}
