package pt.up.fe.comp;

import org.junit.runner.RunWith;
import org.junit.runners.Suite;
import pt.up.fe.comp.cp1.*;

@RunWith(Suite.class)
@Suite.SuiteClasses({
        OurSemanticAnalysisTests.class,
        ZeTests.class,
        SemanticAnalysisTest.class,
        SymbolTableTest.class,
        GrammarTest.class
})
public class RunAllTests {
}
