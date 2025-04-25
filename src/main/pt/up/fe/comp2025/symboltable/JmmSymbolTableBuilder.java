package pt.up.fe.comp2025.symboltable;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;
import pt.up.fe.specs.util.SpecsCheck;

import javax.sound.midi.SysexMessage;
import java.sql.Array;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static pt.up.fe.comp2025.ast.Kind.*;

public class JmmSymbolTableBuilder {

    // In case we want to already check for some semantic errors during symbol table building.
    private List<Report> reports;

    public List<Report> getReports() {
        return reports;
    }

    private static Report newError(JmmNode node, String message) {
        return Report.newError(
                Stage.SEMANTIC,
                node != null ? node.getLine() : 0,
                node != null ? node.getColumn() : 0,
                message,
                null);
    }

    public JmmSymbolTable build(JmmNode root) {

        reports = new ArrayList<>();

        var classDecl = root.getChildren(CLASS_DECL).getFirst();
        SpecsCheck.checkArgument(Kind.CLASS_DECL.check(classDecl), () -> "Expected a class declaration: " + classDecl);
        String className = classDecl.get("name");
        var superClassName = buildSuperClass(classDecl);
        var methods = buildMethods(classDecl);
        var returnTypes = buildReturnTypes(classDecl);
        var params = buildParams(classDecl);
        var locals = buildLocals(classDecl);
        var imports = buildImports(root);
        var fields = buildFields(classDecl);

        // Find methods with the same name
        verifySameNameMethods(methods);

        // Find variables with the same name (fields/fields, locals/locals, params/params, local/params)

        verifySameNameFields(fields);
        verifySameNameLocals(locals);
        verifySameNameParams(params);
        verifySameNameLocalParams(locals, params);


        boolean isSuperClassImported = false;

        // Check if the superclass is imported
        for(var import_method : imports){
            if(import_method.endsWith(superClassName + ']')){
                isSuperClassImported = true;
                break;
            }
        }

        if(!isSuperClassImported && !superClassName.isEmpty()){
            reports.add(newError(classDecl, "Superclass " + superClassName + " is not imported"));
        }


        return new JmmSymbolTable(className,superClassName, methods, returnTypes, params, locals, fields, imports);
    }

    private void verifySameNameParams(Map<String, List<Symbol>> params) {
        for (var entry : params.entrySet()) {
            var methodName = entry.getKey();
            var paramList = entry.getValue();

            for (int i = 0; i < paramList.size(); i++) {
                for (int j = i + 1; j < paramList.size(); j++) {
                    if (paramList.get(i).getName().equals(paramList.get(j).getName())) {
                        reports.add(newError(null, "Parameter " + paramList.get(i).getName() + " is defined more than once in method " + methodName));
                        return;
                    }
                }
            }
        }
    }

    private void verifySameNameLocalParams(Map<String, List<Symbol>> locals, Map<String, List<Symbol>> params) {
        for (var entry : locals.entrySet()) {
            var methodName = entry.getKey();
            var localList = entry.getValue();
            var paramList = params.get(methodName);

            if (paramList != null) {
                for (var local : localList) {
                    for (var param : paramList) {
                        if (local.getName().equals(param.getName())) {
                            reports.add(newError(null, "Local variable " + local.getName() + " is defined more than once in method " + methodName));
                            return;
                        }
                    }
                }
            }
        }
    }

    private void verifySameNameLocals(Map<String, List<Symbol>> locals) {
        for (var entry : locals.entrySet()) {
            var methodName = entry.getKey();
            var localList = entry.getValue();

            for (int i = 0; i < localList.size(); i++) {
                for (int j = i + 1; j < localList.size(); j++) {
                    if (localList.get(i).getName().equals(localList.get(j).getName())) {
                        reports.add(newError(null, "Local variable " + localList.get(i).getName() + " is defined more than once in method " + methodName));
                        return;
                    }
                }
            }
        }
    }

    private void verifySameNameFields(List<Symbol> fields) {
        for (int i = 0; i < fields.size(); i++) {
            for (int j = i + 1; j < fields.size(); j++) {
                if (fields.get(i).getName().equals(fields.get(j).getName())) {
                    reports.add(newError(null, "Field " + fields.get(i).getName() + " is defined more than once"));
                    return;
                }
            }
        }
    }

    private void verifySameNameMethods(List<String> methods) {
        for (int i = 0; i < methods.size(); i++) {
            for (int j = i + 1; j < methods.size(); j++) {
                if (methods.get(i).equals(methods.get(j))) {
                    reports.add(newError(null, "Method " + methods.get(i) + " is defined more than once"));
                    return;
                }
            }
        }
    }


    private Map<String, Type> buildReturnTypes(JmmNode classDecl) {
        Map<String, Type> map = new HashMap<>();

        for (var method : classDecl.getChildren(METHOD_DECL)) {
            var methodName = method.get("name");
            var returnType = method.getChildren(TYPE).getFirst();
            var isArray = returnType.get("array").equals("true");
            map.put(methodName, new Type(returnType.get("value"),isArray));
        }

        return map;
    }


    private Map<String, List<Symbol>> buildParams(JmmNode classDecl) {
        Map<String, List<Symbol>> map = new HashMap<>();

        for (var method : classDecl.getChildren(METHOD_DECL)) {
            var name = method.get("name");
            List<Symbol> symbolList = new ArrayList<>();

            var paramLists = method.getChildren(PARAM);
            if (!paramLists.isEmpty()) {
                for (var param : paramLists) {
                    var paramName = param.get("name");
                    var paramType = param.getChildren(TYPE).getFirst();
                    var typeName = paramType.get("value");
                    var isArray = paramType.get("array").equals("true");
                    var isVararg = paramType.get("vararg").equals("true");

                    var type = new Type(typeName, isArray);

                    type.put("vararg", isVararg ? "true" : "false");

                    symbolList.add(new Symbol(type, paramName));

                    System.out.println(new Symbol(type, paramName));

                }
            }

            map.put(name, symbolList);
        }

        return map;
    }


    private Map<String, List<Symbol>> buildLocals(JmmNode classDecl) {

        Map<String, List<Symbol>> map = new HashMap<>();

        for (var method : classDecl.getChildren(METHOD_DECL)) {
            var name = method.get("name");
            List<Symbol> symbolList = new ArrayList<Symbol>();
            for(var local: method.getChildren(VAR_DECL)){
                var localName = local.get("name");
                var localType = local.getChildren(TYPE).getFirst();
                var typeName = localType.get("value");
                var isArray = localType.get("array").equals("true");

                symbolList.add(new Symbol(new Type(typeName, isArray), localName));

            }

            map.put(name, symbolList);

        }

        return map;
    }

    private List<String> buildMethods(JmmNode classDecl) {

        List<String> methodsResult = new ArrayList<>();

        for(var methods : classDecl.getChildren(METHOD_DECL)){
            var names = methods.get("name");
            methodsResult.add(names);
        }

        return methodsResult;
    }

    private List<String> buildImports(JmmNode root) {
        List<String> importResult = new ArrayList<>();

        for(var imports : root.getChildren(IMPORT_DECL)){
            var names = imports.get("name");
            importResult.add(names);
        }

        return importResult;
    }

    private String buildSuperClass(JmmNode classDecl){
        try{
            return classDecl.get("nameSuper");
        } catch (NullPointerException e){
            return "";
        }
    }

    private List<Symbol> buildFields(JmmNode classDecl){
        List<Symbol> fieldResult = new ArrayList<Symbol>();

        for(var fields : classDecl.getChildren(VAR_DECL)){
            var type = fields.getChildren(TYPE).getFirst();
            var nameVar = fields.get("name");
            var fieldName = type.get("value");
            var isArray = type.get("array").equals("true");
            fieldResult.add(new Symbol(new Type(fieldName,isArray),nameVar));
        }
        return fieldResult;
    }


}
