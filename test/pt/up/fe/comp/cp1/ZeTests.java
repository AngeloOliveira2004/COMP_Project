package pt.up.fe.comp.cp1;

import org.junit.Test;
import pt.up.fe.comp.TestUtils;
import pt.up.fe.specs.util.SpecsIo;

public class ZeTests {
    @Test
    public void varargsInvalid1() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/zeTests/VarargInvalid1.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    @Test
    public void varargsInvalid2() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/zeTests/VarargInvalid2.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    @Test
    public void varargsValid1() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/zeTests/VarargValid1.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void varargsValid2() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/zeTests/VarargValid2.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void ObjectAssignment1() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/zeTests/ObjectAssignment1.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void ObjectAssignment2() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/zeTests/ObjectAssignment2.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    @Test
    public void ObjectAssignment3() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/zeTests/ObjectAssignment3.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    @Test
    public void ObjectAssignment4() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/zeTests/ObjectAssignment4.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void ObjectAssignment5() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/zeTests/ObjectAssignment5.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void ObjectAssignment6() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/zeTests/ObjectAssignment6.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void ObjectAssignment7() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/zeTests/ObjectAssignment7.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }

    @Test
    public void ObjectAssignment8() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/zeTests/ObjectAssignment8.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void ObjectAssignment9() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/cp1/zeTests/ObjectAssignment9.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }
}
