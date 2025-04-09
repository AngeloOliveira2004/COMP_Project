package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.PreorderJmmVisitor;

public class ConstantPropagation extends PreorderJmmVisitor<SymbolTable,Void> {

    @Override
    protected void buildVisitor() {

    }
}
