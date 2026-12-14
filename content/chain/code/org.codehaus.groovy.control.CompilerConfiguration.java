package org.codehaus.groovy.control;

import java.io.File;
import java.io.PrintWriter;
import java.io.Writer;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.StringTokenizer;
import org.apache.groovy.util.Maps;
import org.apache.groovy.util.SystemUtil;
import org.codehaus.groovy.control.BytecodeProcessor;
import org.codehaus.groovy.control.ConfigurationException;
import org.codehaus.groovy.control.ParserPluginFactory;
import org.codehaus.groovy.control.SourceExtensionHandler;
import org.codehaus.groovy.control.customizers.CompilationCustomizer;
import org.codehaus.groovy.control.io.NullWriter;
import org.codehaus.groovy.runtime.StringGroovyMethods;

public class CompilerConfiguration {
    public static final String INVOKEDYNAMIC = "indy";
    public static final String GROOVYDOC = "groovydoc";
    public static final String RUNTIME_GROOVYDOC = "runtimeGroovydoc";
    public static final String PARALLEL_PARSE = "parallelParse";
    public static final String MEM_STUB = "memStub";
    public static final String JDK4 = "1.4";
    public static final String JDK5 = "1.5";
    public static final String JDK6 = "1.6";
    public static final String JDK7 = "1.7";
    public static final String JDK8 = "1.8";
    public static final String JDK9 = "9";
    public static final String JDK10 = "10";
    public static final String JDK11 = "11";
    public static final String JDK12 = "12";
    public static final String JDK13 = "13";
    public static final String JDK14 = "14";
    public static final String JDK15 = "15";
    public static final String JDK16 = "16";
    public static final String JDK17 = "17";
    @Deprecated
    public static final String POST_JDK5 = "1.5";
    @Deprecated
    public static final String PRE_JDK5 = "1.4";
    public static final Map<String, Integer> JDK_TO_BYTECODE_VERSION_MAP = Maps.of((Object)"1.4", (Object)48, (Object)"1.5", (Object)49, (Object)"1.6", (Object)50, (Object)"1.7", (Object)51, (Object)"1.8", (Object)52, (Object)"9", (Object)53, (Object)"10", (Object)54, (Object)"11", (Object)55, (Object)"12", (Object)56, (Object)"13", (Object)57, (Object)"14", (Object)58, (Object)"15", (Object)59, (Object)"16", (Object)60, (Object)"17", (Object)61);
    public static final String[] ALLOWED_JDKS = JDK_TO_BYTECODE_VERSION_MAP.keySet().toArray(new String[JDK_TO_BYTECODE_VERSION_MAP.size()]);
    public static final int ASM_API_VERSION = 589824;
    public static final String DEFAULT_SOURCE_ENCODING = "UTF-8";
    public static final CompilerConfiguration DEFAULT = new /* Unavailable Anonymous Inner Class!! */;
    private int warningLevel;
    private String sourceEncoding;
    private PrintWriter output;
    private File targetDirectory;
    private List<String> classpath;
    private boolean verbose;
    private boolean debug;
    private boolean parameters;
    private int tolerance;
    private String scriptBaseClass;
    private ParserPluginFactory pluginFactory;
    private String defaultScriptExtension;
    private Set<String> scriptExtensions = new LinkedHashSet<String>();
    private boolean recompileGroovySource;
    private int minimumRecompilationInterval;
    private String targetBytecode;
    private boolean previewFeatures;
    private Map<String, Object> jointCompilationOptions;
    private Map<String, Boolean> optimizationOptions;
    private final List<CompilationCustomizer> compilationCustomizers = new LinkedList<CompilationCustomizer>();
    private Set<String> disabledGlobalASTTransformations;
    private BytecodeProcessor bytecodePostprocessor;

    public CompilerConfiguration() {
        this.classpath = new LinkedList<String>();
        this.tolerance = 10;
        this.minimumRecompilationInterval = 100;
        this.warningLevel = 1;
        this.parameters = SystemUtil.getBooleanSafe((String)"groovy.parameters");
        this.previewFeatures = SystemUtil.getBooleanSafe((String)"groovy.preview.features");
        this.sourceEncoding = SystemUtil.getSystemPropertySafe((String)"groovy.source.encoding", (String)SystemUtil.getSystemPropertySafe((String)"file.encoding", (String)DEFAULT_SOURCE_ENCODING));
        this.setTargetDirectorySafe(SystemUtil.getSystemPropertySafe((String)"groovy.target.directory"));
        this.setTargetBytecodeIfValid(SystemUtil.getSystemPropertySafe((String)"groovy.target.bytecode", (String)JDK8));
        this.defaultScriptExtension = SystemUtil.getSystemPropertySafe((String)"groovy.default.scriptExtension", (String)".groovy");
        this.optimizationOptions = new HashMap<String, Boolean>(4);
        this.handleOptimizationOption(this.optimizationOptions, INVOKEDYNAMIC, "groovy.target.indy");
        this.handleOptimizationOption(this.optimizationOptions, GROOVYDOC, "groovy.attach.groovydoc");
        this.handleOptimizationOption(this.optimizationOptions, RUNTIME_GROOVYDOC, "groovy.attach.runtime.groovydoc");
        this.handleOptimizationOption(this.optimizationOptions, PARALLEL_PARSE, "groovy.parallel.parse");
    }

    private void handleOptimizationOption(Map<String, Boolean> options, String optionName, String sysOptionName) {
        boolean optionEnabled;
        String propValue = SystemUtil.getSystemPropertySafe((String)sysOptionName);
        boolean bl = propValue == null ? DEFAULT != null && Boolean.TRUE.equals(DEFAULT.getOptimizationOptions().get(optionName)) : (optionEnabled = Boolean.parseBoolean(propValue));
        if (optionEnabled) {
            options.put(optionName, Boolean.TRUE);
        }
    }

    public CompilerConfiguration(CompilerConfiguration configuration) {
        this.setWarningLevel(configuration.getWarningLevel());
        this.setTargetDirectory(configuration.getTargetDirectory());
        this.setClasspathList(new LinkedList<String>(configuration.getClasspath()));
        this.setVerbose(configuration.getVerbose());
        this.setDebug(configuration.getDebug());
        this.setParameters(configuration.getParameters());
        this.setTolerance(configuration.getTolerance());
        this.setScriptBaseClass(configuration.getScriptBaseClass());
        this.setRecompileGroovySource(configuration.getRecompileGroovySource());
        this.setMinimumRecompilationInterval(configuration.getMinimumRecompilationInterval());
        this.setTargetBytecode(configuration.getTargetBytecode());
        this.setPreviewFeatures(configuration.isPreviewFeatures());
        this.setDefaultScriptExtension(configuration.getDefaultScriptExtension());
        this.setSourceEncoding(configuration.getSourceEncoding());
        Map<String, Object> jointCompilationOptions = configuration.getJointCompilationOptions();
        if (jointCompilationOptions != null) {
            jointCompilationOptions = new HashMap<String, Object>(jointCompilationOptions);
        }
        this.setJointCompilationOptions(jointCompilationOptions);
        this.setPluginFactory(configuration.getPluginFactory());
        this.setDisabledGlobalASTTransformations(configuration.getDisabledGlobalASTTransformations());
        this.setScriptExtensions(new LinkedHashSet<String>(configuration.getScriptExtensions()));
        this.setOptimizationOptions(new HashMap<String, Boolean>(configuration.getOptimizationOptions()));
        this.setBytecodePostprocessor(configuration.getBytecodePostprocessor());
    }

    public CompilerConfiguration(Properties configuration) throws ConfigurationException {
        this();
        this.configure(configuration);
    }

    public static boolean isPostJDK5(String bytecodeVersion) {
        return StringGroovyMethods.isAtLeast((String)bytecodeVersion, (String)"1.5");
    }

    public static boolean isPostJDK7(String bytecodeVersion) {
        return StringGroovyMethods.isAtLeast((String)bytecodeVersion, (String)JDK7);
    }

    public static boolean isPostJDK8(String bytecodeVersion) {
        return StringGroovyMethods.isAtLeast((String)bytecodeVersion, (String)JDK8);
    }

    public static boolean isPostJDK9(String bytecodeVersion) {
        return StringGroovyMethods.isAtLeast((String)bytecodeVersion, (String)JDK9);
    }

    public void configure(Properties configuration) throws ConfigurationException {
        int numeric = this.getWarningLevel();
        String text = configuration.getProperty("groovy.warnings", "likely errors");
        try {
            numeric = Integer.parseInt(text);
        }
        catch (NumberFormatException e) {
            text = text.toLowerCase();
            if (text.equals("none")) {
                numeric = 0;
            }
            if (text.startsWith("likely")) {
                numeric = 1;
            }
            if (text.startsWith("possible")) {
                numeric = 2;
            }
            if (text.startsWith("paranoia")) {
                numeric = 3;
            }
            throw new ConfigurationException("unrecognized groovy.warnings: " + text);
        }
        this.setWarningLevel(numeric);
        text = configuration.getProperty("groovy.source.encoding");
        if (text == null) {
            text = configuration.getProperty("file.encoding", DEFAULT_SOURCE_ENCODING);
        }
        this.setSourceEncoding(text);
        text = configuration.getProperty("groovy.target.directory");
        if (text != null) {
            this.setTargetDirectory(text);
        }
        if ((text = configuration.getProperty("groovy.target.bytecode")) != null) {
            this.setTargetBytecode(text);
        }
        if ((text = configuration.getProperty("groovy.parameters")) != null) {
            this.setParameters(text.equalsIgnoreCase("true"));
        }
        if ((text = configuration.getProperty("groovy.preview.features")) != null) {
            this.setPreviewFeatures(text.equalsIgnoreCase("true"));
        }
        if ((text = configuration.getProperty("groovy.classpath")) != null) {
            this.setClasspath(text);
        }
        if ((text = configuration.getProperty("groovy.output.verbose")) != null) {
            this.setVerbose(text.equalsIgnoreCase("true"));
        }
        if ((text = configuration.getProperty("groovy.output.debug")) != null) {
            this.setDebug(text.equalsIgnoreCase("true"));
        }
        numeric = 10;
        text = configuration.getProperty("groovy.errors.tolerance", JDK10);
        try {
            numeric = Integer.parseInt(text);
        }
        catch (NumberFormatException e) {
            throw new ConfigurationException((Exception)e);
        }
        this.setTolerance(numeric);
        text = configuration.getProperty("groovy.default.scriptExtension");
        if (text != null) {
            this.setDefaultScriptExtension(text);
        }
        if ((text = configuration.getProperty("groovy.script.base")) != null) {
            this.setScriptBaseClass(text);
        }
        if ((text = configuration.getProperty("groovy.recompile")) != null) {
            this.setRecompileGroovySource(text.equalsIgnoreCase("true"));
        }
        numeric = 100;
        text = configuration.getProperty("groovy.recompile.minimumIntervall");
        try {
            if (text == null) {
                text = configuration.getProperty("groovy.recompile.minimumInterval");
            }
            if (text != null) {
                numeric = Integer.parseInt(text);
            }
        }
        catch (NumberFormatException e) {
            throw new ConfigurationException((Exception)e);
        }
        this.setMinimumRecompilationInterval(numeric);
        text = configuration.getProperty("groovy.disabled.global.ast.transformations");
        if (text != null) {
            String[] classNames = text.split(",\\s*}");
            HashSet<String> disabledTransforms = new HashSet<String>(Arrays.asList(classNames));
            this.setDisabledGlobalASTTransformations(disabledTransforms);
        }
    }

    public int getWarningLevel() {
        return this.warningLevel;
    }

    public void setWarningLevel(int level) {
        this.warningLevel = level < 0 || level > 3 ? 1 : level;
    }

    public String getSourceEncoding() {
        return this.sourceEncoding;
    }

    public void setSourceEncoding(String encoding) {
        this.sourceEncoding = Optional.ofNullable(encoding).orElse(DEFAULT_SOURCE_ENCODING);
    }

    @Deprecated
    public PrintWriter getOutput() {
        return this.output;
    }

    @Deprecated
    public void setOutput(PrintWriter output) {
        this.output = output == null ? new PrintWriter((Writer)NullWriter.DEFAULT) : output;
    }

    public File getTargetDirectory() {
        return this.targetDirectory;
    }

    public void setTargetDirectory(String directory) {
        this.setTargetDirectorySafe(directory);
    }

    private void setTargetDirectorySafe(String directory) {
        this.targetDirectory = directory != null && directory.length() > 0 ? new File(directory) : null;
    }

    public void setTargetDirectory(File directory) {
        this.targetDirectory = directory;
    }

    public List<String> getClasspath() {
        return this.classpath;
    }

    public void setClasspath(String classpath) {
        this.classpath = new LinkedList<String>();
        StringTokenizer tokenizer = new StringTokenizer(classpath, File.pathSeparator);
        while (tokenizer.hasMoreTokens()) {
            this.classpath.add(tokenizer.nextToken());
        }
    }

    public void setClasspathList(List<String> parts) {
        this.classpath = new LinkedList<String>(parts);
    }

    public boolean getVerbose() {
        return this.verbose;
    }

    public void setVerbose(boolean verbose) {
        this.verbose = verbose;
    }

    public boolean getDebug() {
        return this.debug;
    }

    public void setDebug(boolean debug) {
        this.debug = debug;
    }

    public boolean getParameters() {
        return this.parameters;
    }

    public void setParameters(boolean parameters) {
        this.parameters = parameters;
    }

    public int getTolerance() {
        return this.tolerance;
    }

    public void setTolerance(int tolerance) {
        this.tolerance = tolerance;
    }

    public String getScriptBaseClass() {
        return this.scriptBaseClass;
    }

    public void setScriptBaseClass(String scriptBaseClass) {
        this.scriptBaseClass = scriptBaseClass;
    }

    public ParserPluginFactory getPluginFactory() {
        if (this.pluginFactory == null) {
            this.pluginFactory = !Boolean.parseBoolean(SystemUtil.getSystemPropertySafe((String)"groovy.antlr4", (String)"true")) ? ParserPluginFactory.antlr2() : ParserPluginFactory.antlr4();
        }
        return this.pluginFactory;
    }

    public void setPluginFactory(ParserPluginFactory pluginFactory) {
        this.pluginFactory = pluginFactory;
    }

    public void setScriptExtensions(Set<String> scriptExtensions) {
        this.scriptExtensions = Optional.ofNullable(scriptExtensions).orElseGet(LinkedHashSet::new);
    }

    public Set<String> getScriptExtensions() {
        if (this.scriptExtensions == null || this.scriptExtensions.isEmpty()) {
            this.scriptExtensions = SourceExtensionHandler.getRegisteredExtensions((ClassLoader)this.getClass().getClassLoader());
        }
        return this.scriptExtensions;
    }

    public String getDefaultScriptExtension() {
        return this.defaultScriptExtension;
    }

    public void setDefaultScriptExtension(String defaultScriptExtension) {
        this.defaultScriptExtension = defaultScriptExtension;
    }

    public boolean getRecompileGroovySource() {
        return this.recompileGroovySource;
    }

    public void setRecompileGroovySource(boolean recompile) {
        this.recompileGroovySource = recompile;
    }

    public int getMinimumRecompilationInterval() {
        return this.minimumRecompilationInterval;
    }

    public void setMinimumRecompilationInterval(int time) {
        this.minimumRecompilationInterval = Math.max(0, time);
    }

    public void setTargetBytecode(String version) {
        this.setTargetBytecodeIfValid(version);
    }

    private void setTargetBytecodeIfValid(String version) {
        if (JDK_TO_BYTECODE_VERSION_MAP.containsKey(version)) {
            this.targetBytecode = version;
        }
    }

    public String getTargetBytecode() {
        return this.targetBytecode;
    }

    public boolean isPreviewFeatures() {
        return this.previewFeatures;
    }

    public void setPreviewFeatures(boolean previewFeatures) {
        this.previewFeatures = previewFeatures;
    }

    public Map<String, Object> getJointCompilationOptions() {
        return this.jointCompilationOptions;
    }

    public void setJointCompilationOptions(Map<String, Object> options) {
        this.jointCompilationOptions = options;
    }

    public Map<String, Boolean> getOptimizationOptions() {
        return this.optimizationOptions;
    }

    public void setOptimizationOptions(Map<String, Boolean> options) {
        if (options == null) {
            throw new IllegalArgumentException("provided option map must not be null");
        }
        this.optimizationOptions = options;
    }

    public CompilerConfiguration addCompilationCustomizers(CompilationCustomizer ... customizers) {
        if (customizers == null) {
            throw new IllegalArgumentException("provided customizers list must not be null");
        }
        Collections.addAll(this.compilationCustomizers, customizers);
        return this;
    }

    public List<CompilationCustomizer> getCompilationCustomizers() {
        return this.compilationCustomizers;
    }

    public Set<String> getDisabledGlobalASTTransformations() {
        return this.disabledGlobalASTTransformations;
    }

    public void setDisabledGlobalASTTransformations(Set<String> disabledGlobalASTTransformations) {
        this.disabledGlobalASTTransformations = disabledGlobalASTTransformations;
    }

    public BytecodeProcessor getBytecodePostprocessor() {
        return this.bytecodePostprocessor;
    }

    public void setBytecodePostprocessor(BytecodeProcessor bytecodePostprocessor) {
        this.bytecodePostprocessor = bytecodePostprocessor;
    }

    public boolean isIndyEnabled() {
        Boolean indyEnabled = this.getOptimizationOptions().get(INVOKEDYNAMIC);
        return Optional.ofNullable(indyEnabled).orElse(Boolean.FALSE);
    }

    public boolean isGroovydocEnabled() {
        Boolean groovydocEnabled = this.getOptimizationOptions().get(GROOVYDOC);
        return Optional.ofNullable(groovydocEnabled).orElse(Boolean.FALSE);
    }

    public boolean isRuntimeGroovydocEnabled() {
        Boolean runtimeGroovydocEnabled = this.getOptimizationOptions().get(RUNTIME_GROOVYDOC);
        return Optional.ofNullable(runtimeGroovydocEnabled).orElse(Boolean.FALSE);
    }
}
