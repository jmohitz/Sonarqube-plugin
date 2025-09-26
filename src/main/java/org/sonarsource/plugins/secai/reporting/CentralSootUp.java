package org.sonarsource.plugins.secai.reporting;

import guru.nidi.graphviz.engine.Format;
import guru.nidi.graphviz.engine.Graphviz;
import org.apache.commons.lang3.StringEscapeUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.sonarsource.plugins.secai.utils.ResourceService;
import sootup.codepropertygraph.ast.AstCreator;
import sootup.codepropertygraph.cdg.CdgCreator;
import sootup.codepropertygraph.cfg.CfgCreator;
import sootup.codepropertygraph.cpg.CpgCreator;
import sootup.codepropertygraph.ddg.DdgCreator;
import sootup.codepropertygraph.propertygraph.PropertyGraph;
import sootup.codepropertygraph.propertygraph.nodes.PropertyGraphNode;
import sootup.codepropertygraph.propertygraph.util.PropertyGraphToDotConverter;
import sootup.core.inputlocation.AnalysisInputLocation;
import sootup.core.jimple.common.stmt.Stmt;
import sootup.core.types.Type;
import sootup.java.bytecode.frontend.inputlocation.JavaClassPathAnalysisInputLocation;
import sootup.java.core.JavaSootClass;
import sootup.java.core.JavaSootMethod;
import sootup.java.core.views.JavaView;

import org.deeplearning4j.models.embeddings.loader.WordVectorSerializer;
import org.deeplearning4j.models.word2vec.Word2Vec;
import org.nd4j.linalg.api.ndarray.INDArray;
import org.nd4j.linalg.factory.Nd4j;

import java.text.Normalizer;

import guru.nidi.graphviz.model.*;
import guru.nidi.graphviz.parse.Parser;
import static guru.nidi.graphviz.attribute.Attributes.attr;

import java.io.File;
import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

public class CentralSootUp {

    private static CentralSootUp INSTANCE = null;

    private Logger LOGGER = LoggerFactory.getLogger(CentralSootUp.class);

    private Map<String, JavaSootClass> classes = new HashMap<>();
    private Map<String, Object> methodCPGs = new HashMap<>();
    private String baseDir;

    private CentralSootUp(String jarPath) {
        AnalysisInputLocation inputLocation = new JavaClassPathAnalysisInputLocation(jarPath);
        JavaView view = new JavaView(inputLocation);

        for (JavaSootClass javaSootClass : view.getClasses().collect(Collectors.toList())) {
            classes.put(javaSootClass.getName(), javaSootClass);
        }
    }

    public static CentralSootUp getInstance() throws NoCentralSootUpInstanceException {
        if (INSTANCE == null) {
            throw new NoCentralSootUpInstanceException();
        }

        return INSTANCE;
    }

    public static CentralSootUp newInstance(String jarPath, String baseDir) {
        INSTANCE = new CentralSootUp(jarPath);
        INSTANCE.baseDir = baseDir;
        return INSTANCE;
    }

    public Map<String, JavaSootClass> getSootClasses() {
        return classes;
    }

    public JavaSootClass getSootClass(String name) {
        return classes.get(name);
    }

    /**
     *
     * @param method String "class: returnType method(param1,param2)" split by " ", the parameters are only the types
     * @param sootClass
     * @return
     */
    public JavaSootMethod getSootMethod(String[] method, JavaSootClass sootClass) {
        if (method.length != 3 || sootClass == null) return null; // Defensive fix for malformed input
        String returnType = method[1];
        String methodName = method[2].substring(0, method[2].indexOf("("));
        String[] methodParameters = method[2].substring(method[2].indexOf("(") + 1, method[2].indexOf(")")).split(",");
        List<String> parameterTypes = methodParameters[0].isBlank() ? List.of() : List.of(methodParameters);

        JavaSootMethod javaSootMethod = null;
        Set<JavaSootMethod> possibleMethods = sootClass.getMethodsByName(methodName);
        for (JavaSootMethod sootMethod : possibleMethods) {
            if (sootMethod.getReturnType().toString().equals(returnType)
                    && compareParameterTypes(sootMethod.getParameterTypes(), parameterTypes)) {
                javaSootMethod = sootMethod;
            }
        }
        return javaSootMethod;
    }

    public JavaSootMethod getSootMethod(String[] method) {
        return getSootMethod(method, classes.get(method[0].substring(0, method[0].length() - 1)));
    }

    public String getCPG(String key, String violatingLine) throws Exception {
        String dotGraph = null;

        AstCreator astCreator = new AstCreator();
        CfgCreator cfgCreator = new CfgCreator();
        CdgCreator cdgCreator = new CdgCreator();
        DdgCreator ddgCreator = new DdgCreator();

        CpgCreator cpgCreator = new CpgCreator(astCreator, cfgCreator, cdgCreator, ddgCreator);

        //Getting for key mapped Soot Method
        JavaSootMethod method = CentralSootUp.getInstance().getSootMethod(key.split(" "));

        PropertyGraph cpg = cpgCreator.createCpg(method);

        dotGraph = new PropertyGraphToDotConverter().convert(cpg);

        MutableGraph graph = new Parser().read(dotGraph);

        //TODO: unknown why Error occurs attr unknown, although attr is set
        for (MutableNode node : graph.nodes()) {
            String rawLabel = node.get("label").toString();
            String label = StringEscapeUtils.unescapeHtml4(rawLabel);

            node.add(attr("violation", Objects.equals(label, violatingLine) ? 1 : 0));

            //Adding node type from cpg, as cpg cant create attribute "type" on its own
            for (PropertyGraphNode pnode : cpg.getNodes()) {
                if (label.equals(pnode.toString()) || rawLabel.equals(pnode.toString())) {
                    node.add(attr("type", pnode.getClass().getSimpleName()));
                    break;
                }
            }

            //converting node labels to vectors
            //TODO: Word2Vec parser file-location problems
//            String word2vec = ResourceService.getWordTwoVec();
//            Word2VecParser.loadModel(word2vec);
//            //Word2VecParser.loadModel("jimple_word2vec.bin");
//
//            float[] vector = Word2VecParser.labelToVector(label);
//            System.out.println(word2vec);
//            node.add(attr("label", String.valueOf(vector[0])));
        }

//        if (!methodCPGs.containsKey(key)) {
//            if (!correctKeyFormat(key))
//                throw new MalformedInputException("The key should be formatted as " +
//                        "\"fully.qualified.ClassName: returnType methodName(p1,p2)\" but was \"" + key + "\"");
//
//            methodCPGs.put(key, "constructor of CPG class"); // TODO: Tom should write a class
//        }
        dotGraph = Graphviz.fromGraph(graph).render(Format.DOT).toString();

        return dotGraph;
    }

    /**
     * Find the SootUp Stmt that relates to the given CodeSnippet in the given JavaSootMethod and uses the specified parameter
     * @param codeSnippet
     * @param sootMethod
     * @param parameter
     * @return
     */
    public Stmt getRelevantStmt(CodeSnippet codeSnippet, JavaSootMethod sootMethod, Parameter parameter) throws MalformedInputException {
        LOGGER.debug("Looking for SootUp statement of '{}' with parameter {}", codeSnippet.getJimpleStatement(), parameter);
        int line = codeSnippet.getStartLine();
        String methodName = codeSnippet.getMethodName().startsWith("new ")
                ? "<init>"
                : codeSnippet.getMethodName();

        // varReplacerX -> literal? Have seen String literal and int literal -> can just take parameter.getValue()
        // e.g.:
        //  CogniCrypt: signature = getInstance(varReplacer11)
        //  SootUp: signature = staticinvoke <java.security.Signature: java.security.Signature getInstance(java.lang.String)>("SHA")
        //  Java: Signature signature = Signature.getInstance("SHA");
        String variable = parameter.getJimpleVar();
        if (variable.matches("varReplacer\\d+")) {
            variable = parameter.getValue();
        }

        for (Stmt stmt : sootMethod.getBody().getStmts()) {
            String statement = stmt.toString();
            LOGGER.trace("Current statement: {}", statement);

            // if multiple values are assigned to the same name they get numbered with "#i"
            // -> save last version of that -> since we go in order this should be the correct version (branching?)
            if (parameter.isVariable() && statement.startsWith(parameter.getValue() + "#")) {
                variable = statement.split(" :?= ")[0];
            }

            if (parameter.isVariable()) {
                if (statement.startsWith(variable + " = $") || statement.startsWith(variable + " = (")) {
                    // for array assignments and objects the later method call might use the preliminary jimple name
                    // instead of the name that was assigned at a later point
                    // -> save last string assigned to the name
                    variable = statement.split(" = ")[1];

                    // if the assigned value is an object, the right side might be "(fully.qualified.ClassName) jimpleVar"
                    // -> only take final part with the variable name
                    variable = variable.contains(" ")
                            ? variable.substring(variable.lastIndexOf(" ") + 1)
                            : variable;

                    // remove possible trailing ">"
                    variable = variable.endsWith(">") ? variable.substring(0, variable.length() - 1) : variable;
                } else if (statement.endsWith(variable)) {
                    // objects might be assigned to the actual parameter name and then later
                    // reassigned to a pointer "#lX" (first if will have saved the jimple object name)
                    variable = statement.split(" = ")[0];
                }
            }

            // if the line is within the bounds of the statement, and it contains both the parameter and the method we
            // are looking for, we found the statement containing the error line
            if (stmt.getPositionInfo().getStmtPosition().getFirstLine() <= line
                    && stmt.getPositionInfo().getStmtPosition().getLastLine() >= line
                    && (containsParameterVersion(statement, parameter.getJimpleVar())
                        || containsParameterVersion(statement, variable))
                    && statement.contains(" " + methodName + "(")) {
                // don't want to save #lX pointers
                if (!variable.startsWith("#")) {
                    parameter.addJimpleVar(variable);
                }
                return stmt;
            }
        }

        // sometimes a variable is defined in Java but only an immediate String literal in jimple
        // e.g.:
        //  CogniCrypt: c = getInstance(alg)
        //  SootUp: c = staticinvoke <javax.crypto.Cipher: javax.crypto.Cipher getInstance(java.lang.String)>("AES")
        //  Java: String alg = "AES"; Cipher c = Cipher.getInstance(alg);
        //  -> try to find stmt without using the parameter (might be less accurate? Haven't compared)
        return getRelevantStmt(codeSnippet, sootMethod);
    }

    private boolean containsParameterVersion(String statement, String parameter) {
        boolean matchStart = statement.contains("(" + parameter) || statement.contains(", " + parameter);
        boolean matchEnd = statement.contains(parameter + ")") || statement.contains(parameter + ", ");
        return matchStart && matchEnd;
    }

    /**
     * Find the SootUp Stmt that relates to the given CodeSnippet in the given JavaSootMethod.
     * The CodeSnippet object must have a jimple statement
     * @param codeSnippet
     * @param sootMethod
     * @return
     */
    public Stmt getRelevantStmt(CodeSnippet codeSnippet, JavaSootMethod sootMethod) throws MalformedInputException {
        LOGGER.debug("Looking for SootUp statement of '{}' without a specified parameter", codeSnippet.getJimpleStatement());

        String jimpleStatement = codeSnippet.getJimpleStatement();
        if (jimpleStatement == null)
            throw new MalformedInputException("The CodeSnippet object must have a jimple statement");

        int line = codeSnippet.getStartLine();
        String methodName = codeSnippet.getMethodName().startsWith("new ")
                ? "<init>"
                : codeSnippet.getMethodName();
        String originalObject = jimpleStatement.contains(" ")
                ? jimpleStatement.substring(0, jimpleStatement.indexOf(" "))
                : jimpleStatement.substring(0, jimpleStatement.indexOf("."));
        String object = originalObject;

        for (Stmt stmt : sootMethod.getBody().getStmts()) {
            String statement = stmt.toString();
            LOGGER.trace("Current statement: {}", statement);

            if (statement.endsWith(object)) {
                object = statement.split(" = ")[0];
            } else if (statement.startsWith(object + " = $") || statement.startsWith(object + " = (")) {
                object = statement.split(" = ")[1];

                // depending on what was assigned, cut down to last section
                object = object.contains(" ")
                        ? object.substring(object.lastIndexOf(" ") + 1).replace(">", "")
                        : object;
            }

            // if the line is within the bounds of the statement, starts with the object and contains the method we
            // are looking for, we found the statement containing the error line
            if (stmt.getPositionInfo().getStmtPosition().getFirstLine() <= line
                    && stmt.getPositionInfo().getStmtPosition().getLastLine() >= line
                    && (operatesOnObject(statement, object) || operatesOnObject(statement, originalObject))
                    && statement.contains(" " + methodName + "(")) {
                return stmt;
            }
        }
        return null;
    }

    private boolean operatesOnObject(String statement, String object) {
        return (statement.startsWith(object)
                || statement.startsWith("virtualinvoke " + object)
                || statement.startsWith("specialinvoke " + object)
                || statement.startsWith("staticinvoke " + object));
    }

    public File getFile(String className) {
        return new File(baseDir, getPath(className));
    }

    public String getPath(String className) {
        String path = classes.get(className).getClassSource().getSourcePath().toString();
        return "src/main/java/" +
                path.replaceFirst("(\\$\\w+)?\\.class", ".java");
    }

    protected boolean compareParameterTypes(List<Type> found, List<String> wanted) {
        if (found.size() != wanted.size()) return false;
        for (int i = 0; i < wanted.size(); i++) {
            if (!found.get(i).toString().equals(wanted.get(i))) return false;
        }
        return true;
    }

    public static class NoCentralSootUpInstanceException extends Exception {

        public NoCentralSootUpInstanceException() {
            super("No CentralSootUp instance created with a jar path.");
        }
    }
}
