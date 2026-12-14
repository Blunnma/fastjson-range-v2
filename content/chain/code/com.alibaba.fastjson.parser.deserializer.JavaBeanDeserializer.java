package com.alibaba.fastjson.parser.deserializer;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONException;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.PropertyNamingStrategy;
import com.alibaba.fastjson.parser.DefaultJSONParser;
import com.alibaba.fastjson.parser.Feature;
import com.alibaba.fastjson.parser.JSONLexer;
import com.alibaba.fastjson.parser.JSONLexerBase;
import com.alibaba.fastjson.parser.JSONToken;
import com.alibaba.fastjson.parser.ParseContext;
import com.alibaba.fastjson.parser.ParserConfig;
import com.alibaba.fastjson.parser.deserializer.DefaultFieldDeserializer;
import com.alibaba.fastjson.parser.deserializer.EnumDeserializer;
import com.alibaba.fastjson.parser.deserializer.FieldDeserializer;
import com.alibaba.fastjson.parser.deserializer.MapDeserializer;
import com.alibaba.fastjson.parser.deserializer.ObjectDeserializer;
import com.alibaba.fastjson.util.FieldInfo;
import com.alibaba.fastjson.util.JavaBeanInfo;
import com.alibaba.fastjson.util.TypeUtils;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.lang.reflect.Type;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.Arrays;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/*
 * This class specifies class file version 49.0 but uses Java 6 signatures.  Assumed Java 6.
 */
public class JavaBeanDeserializer
implements ObjectDeserializer {
    private final FieldDeserializer[] fieldDeserializers;
    protected final FieldDeserializer[] sortedFieldDeserializers;
    protected final Class<?> clazz;
    public final JavaBeanInfo beanInfo;
    private ConcurrentMap<String, Object> extraFieldDeserializers;
    private final Map<String, FieldDeserializer> alterNameFieldDeserializers;
    private transient long[] smartMatchHashArray;
    private transient short[] smartMatchHashArrayMapping;
    private transient long[] hashArray;
    private transient short[] hashArrayMapping;

    public JavaBeanDeserializer(ParserConfig config, Class<?> clazz) {
        this(config, clazz, clazz);
    }

    public JavaBeanDeserializer(ParserConfig config, Class<?> clazz, Type type) {
        this(config, JavaBeanInfo.build(clazz, (Type)type, (PropertyNamingStrategy)config.propertyNamingStrategy, (boolean)config.fieldBased, (boolean)config.compatibleWithJavaBean));
    }

    public JavaBeanDeserializer(ParserConfig config, JavaBeanInfo beanInfo) {
        FieldDeserializer fieldDeserializer;
        this.clazz = beanInfo.clazz;
        this.beanInfo = beanInfo;
        HashMap<String, FieldDeserializer> alterNameFieldDeserializers = null;
        this.sortedFieldDeserializers = new FieldDeserializer[beanInfo.sortedFields.length];
        for (FieldInfo fieldInfo : beanInfo.sortedFields) {
            this.sortedFieldDeserializers[i] = fieldDeserializer = config.createFieldDeserializer(config, beanInfo, fieldInfo);
            for (String name : fieldInfo.alternateNames) {
                if (alterNameFieldDeserializers == null) {
                    alterNameFieldDeserializers = new HashMap<String, FieldDeserializer>();
                }
                alterNameFieldDeserializers.put(name, fieldDeserializer);
            }
        }
        this.alterNameFieldDeserializers = alterNameFieldDeserializers;
        this.fieldDeserializers = new FieldDeserializer[beanInfo.fields.length];
        for (FieldInfo fieldInfo : beanInfo.fields) {
            this.fieldDeserializers[i] = fieldDeserializer = this.getFieldDeserializer(fieldInfo.name);
        }
    }

    public FieldDeserializer getFieldDeserializer(String key) {
        return this.getFieldDeserializer(key, null);
    }

    public FieldDeserializer getFieldDeserializer(String key, int[] setFlags) {
        if (key == null) {
            return null;
        }
        int low = 0;
        int high = this.sortedFieldDeserializers.length - 1;
        while (low <= high) {
            int mid = low + high >>> 1;
            String fieldName = this.sortedFieldDeserializers[mid].fieldInfo.name;
            int cmp = fieldName.compareTo(key);
            if (cmp < 0) {
                low = mid + 1;
                continue;
            }
            if (cmp > 0) {
                high = mid - 1;
                continue;
            }
            if (JavaBeanDeserializer.isSetFlag(mid, setFlags)) {
                return null;
            }
            return this.sortedFieldDeserializers[mid];
        }
        if (this.alterNameFieldDeserializers != null) {
            return this.alterNameFieldDeserializers.get(key);
        }
        return null;
    }

    public FieldDeserializer getFieldDeserializer(long hash) {
        short setterIndex;
        int pos;
        if (this.hashArray == null) {
            long[] hashArray = new long[this.sortedFieldDeserializers.length];
            for (int i = 0; i < this.sortedFieldDeserializers.length; ++i) {
                hashArray[i] = TypeUtils.fnv1a_64((String)this.sortedFieldDeserializers[i].fieldInfo.name);
            }
            Arrays.sort(hashArray);
            this.hashArray = hashArray;
        }
        if ((pos = Arrays.binarySearch(this.hashArray, hash)) < 0) {
            return null;
        }
        if (this.hashArrayMapping == null) {
            short[] mapping = new short[this.hashArray.length];
            Arrays.fill(mapping, (short)-1);
            for (int i = 0; i < this.sortedFieldDeserializers.length; ++i) {
                int p = Arrays.binarySearch(this.hashArray, TypeUtils.fnv1a_64((String)this.sortedFieldDeserializers[i].fieldInfo.name));
                if (p < 0) continue;
                mapping[p] = (short)i;
            }
            this.hashArrayMapping = mapping;
        }
        if ((setterIndex = this.hashArrayMapping[pos]) != -1) {
            return this.sortedFieldDeserializers[setterIndex];
        }
        return null;
    }

    static boolean isSetFlag(int i, int[] setFlags) {
        if (setFlags == null) {
            return false;
        }
        int flagIndex = i / 32;
        int bitIndex = i % 32;
        return flagIndex < setFlags.length && (setFlags[flagIndex] & 1 << bitIndex) != 0;
    }

    public Object createInstance(DefaultJSONParser parser, Type type) {
        Object object;
        if (type instanceof Class && this.clazz.isInterface()) {
            Class clazz = (Class)type;
            ClassLoader loader = Thread.currentThread().getContextClassLoader();
            JSONObject obj = new JSONObject();
            Object proxy = Proxy.newProxyInstance(loader, new Class[]{clazz}, obj);
            return proxy;
        }
        if (this.beanInfo.defaultConstructor == null && this.beanInfo.factoryMethod == null) {
            return null;
        }
        if (this.beanInfo.factoryMethod != null && this.beanInfo.defaultConstructorParameterSize > 0) {
            return null;
        }
        try {
            Constructor constructor = this.beanInfo.defaultConstructor;
            if (this.beanInfo.defaultConstructorParameterSize == 0) {
                object = constructor != null ? constructor.newInstance(new Object[0]) : this.beanInfo.factoryMethod.invoke(null, new Object[0]);
            } else {
                ParseContext context = parser.getContext();
                if (context == null || context.object == null) {
                    throw new JSONException("can't create non-static inner class instance.");
                }
                if (!(type instanceof Class)) {
                    throw new JSONException("can't create non-static inner class instance.");
                }
                String typeName = ((Class)type).getName();
                int lastIndex = typeName.lastIndexOf(36);
                String parentClassName = typeName.substring(0, lastIndex);
                Object ctxObj = context.object;
                String parentName = ctxObj.getClass().getName();
                Object param = null;
                if (!parentName.equals(parentClassName)) {
                    ParseContext parentContext = context.parent;
                    if (parentContext != null && parentContext.object != null && ("java.util.ArrayList".equals(parentName) || "java.util.List".equals(parentName) || "java.util.Collection".equals(parentName) || "java.util.Map".equals(parentName) || "java.util.HashMap".equals(parentName)) && (parentName = parentContext.object.getClass().getName()).equals(parentClassName)) {
                        param = parentContext.object;
                    }
                } else {
                    param = ctxObj;
                }
                if (param == null) {
                    throw new JSONException("can't create non-static inner class instance.");
                }
                object = constructor.newInstance(param);
            }
        }
        catch (JSONException e) {
            throw e;
        }
        catch (Exception e) {
            throw new JSONException("create instance error, class " + this.clazz.getName(), (Throwable)e);
        }
        if (parser != null && parser.lexer.isEnabled(Feature.InitStringFieldAsEmpty)) {
            for (FieldInfo fieldInfo : this.beanInfo.fields) {
                if (fieldInfo.fieldClass != String.class) continue;
                try {
                    fieldInfo.set(object, (Object)"");
                }
                catch (Exception e) {
                    throw new JSONException("create instance error, class " + this.clazz.getName(), (Throwable)e);
                }
            }
        }
        return object;
    }

    public <T> T deserialze(DefaultJSONParser parser, Type type, Object fieldName) {
        return this.deserialze(parser, type, fieldName, 0);
    }

    public <T> T deserialze(DefaultJSONParser parser, Type type, Object fieldName, int features) {
        return this.deserialze(parser, type, fieldName, null, features, null);
    }

    public <T> T deserialzeArrayMapping(DefaultJSONParser parser, Type type, Object fieldName, Object object) {
        JSONLexer lexer = parser.lexer;
        if (lexer.token() != 14) {
            throw new JSONException("error");
        }
        object = this.createInstance(parser, type);
        int size = this.sortedFieldDeserializers.length;
        for (int i = 0; i < size; ++i) {
            char seperator = i == size - 1 ? (char)']' : ',';
            FieldDeserializer fieldDeser = this.sortedFieldDeserializers[i];
            Class fieldClass = fieldDeser.fieldInfo.fieldClass;
            if (fieldClass == Integer.TYPE) {
                int value = lexer.scanInt(seperator);
                fieldDeser.setValue(object, value);
                continue;
            }
            if (fieldClass == String.class) {
                String value = lexer.scanString(seperator);
                fieldDeser.setValue(object, value);
                continue;
            }
            if (fieldClass == Long.TYPE) {
                long value = lexer.scanLong(seperator);
                fieldDeser.setValue(object, value);
                continue;
            }
            if (fieldClass.isEnum()) {
                Enum value;
                char ch = lexer.getCurrent();
                if (ch == '\"' || ch == 'n') {
                    value = lexer.scanEnum(fieldClass, parser.getSymbolTable(), seperator);
                } else if (ch >= '0' && ch <= '9') {
                    int ordinal = lexer.scanInt(seperator);
                    EnumDeserializer enumDeser = (EnumDeserializer)((DefaultFieldDeserializer)fieldDeser).getFieldValueDeserilizer(parser.getConfig());
                    value = enumDeser.valueOf(ordinal);
                } else {
                    value = this.scanEnum(lexer, seperator);
                }
                fieldDeser.setValue(object, value);
                continue;
            }
            if (fieldClass == Boolean.TYPE) {
                boolean value = lexer.scanBoolean(seperator);
                fieldDeser.setValue(object, value);
                continue;
            }
            if (fieldClass == Float.TYPE) {
                float value = lexer.scanFloat(seperator);
                fieldDeser.setValue(object, (Object)Float.valueOf(value));
                continue;
            }
            if (fieldClass == Double.TYPE) {
                double value = lexer.scanDouble(seperator);
                fieldDeser.setValue(object, (Object)value);
                continue;
            }
            if (fieldClass == Date.class && lexer.getCurrent() == '1') {
                long longValue = lexer.scanLong(seperator);
                fieldDeser.setValue(object, (Object)new Date(longValue));
                continue;
            }
            if (fieldClass == BigDecimal.class) {
                BigDecimal value = lexer.scanDecimal(seperator);
                fieldDeser.setValue(object, (Object)value);
                continue;
            }
            lexer.nextToken(14);
            Object value = parser.parseObject(fieldDeser.fieldInfo.fieldType, (Object)fieldDeser.fieldInfo.name);
            fieldDeser.setValue(object, value);
            if (lexer.token() == 15) break;
            this.check(lexer, seperator == ']' ? 15 : 16);
        }
        lexer.nextToken(16);
        return (T)object;
    }

    protected void check(JSONLexer lexer, int token) {
        if (lexer.token() != token) {
            throw new JSONException("syntax error");
        }
    }

    protected Enum<?> scanEnum(JSONLexer lexer, char seperator) {
        throw new JSONException("illegal enum. " + lexer.info());
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     * Unable to fully structure code
     * Could not resolve type clashes
     */
    protected <T> T deserialze(DefaultJSONParser parser, Type type, Object fieldName, Object object, int features, int[] setFlags) {
        block128: {
            if (type == JSON.class || type == JSONObject.class) {
                return (T)parser.parse();
            }
            lexer = (JSONLexerBase)parser.lexer;
            config = parser.getConfig();
            token = lexer.token();
            if (token == 8) {
                lexer.nextToken(16);
                return null;
            }
            context = parser.getContext();
            if (object != null && context != null) {
                context = context.parent;
            }
            childContext = null;
            fieldValues = null;
            if (token == 13) {
                lexer.nextToken(16);
                if (object == null) {
                    object = this.createInstance(parser, type);
                }
                var13_13 = object;
                return (T)var13_13;
            }
            if (token == 14) {
                mask = Feature.SupportArrayToBean.mask;
                v0 = isSupportArrayToBean = (this.beanInfo.parserFeatures & mask) != 0 || lexer.isEnabled(Feature.SupportArrayToBean) != false || (features & mask) != 0;
                if (isSupportArrayToBean) {
                    var15_27 = this.deserialzeArrayMapping(parser, type, fieldName, object);
                    return var15_27;
                }
            }
            if (token == 12 || token == 16) break block129;
            if (lexer.isBlankInput()) {
                mask = null;
                return mask;
            }
            if (token == 4) {
                strVal = lexer.stringVal();
                if (strVal.length() == 0) {
                    lexer.nextToken();
                    isSupportArrayToBean = null;
                    return isSupportArrayToBean;
                }
                if (this.beanInfo.jsonType != null) {
                    for (Class seeAlsoClass : this.beanInfo.jsonType.seeAlso()) {
                        if (!Enum.class.isAssignableFrom(seeAlsoClass)) continue;
                        try {
                            var19_48 = e = Enum.valueOf(seeAlsoClass, strVal);
                        }
                        catch (IllegalArgumentException e) {
                            continue;
                        }
                        return var19_48;
                    }
                }
                break block128;
            }
            if (token != 5) break block128;
            strVal = lexer.getCalendar();
        }
        if (token != 14 || lexer.getCurrent() != ']') ** GOTO lbl-1000
        lexer.next();
        lexer.nextToken();
        strVal = null;
        return strVal;
lbl-1000:
        // 1 sources

        {
            block129: {
                buf = new StringBuffer().append("syntax error, expect {, actual ").append(lexer.tokenName()).append(", pos ").append(lexer.pos());
                if (fieldName instanceof String) {
                    buf.append(", fieldName ").append(fieldName);
                }
                buf.append(", fastjson-version ").append("1.2.47");
                throw new JSONException(buf.toString());
            }
            if (parser.resolveStatus == 2) {
                parser.resolveStatus = 0;
            }
            typeKey = this.beanInfo.typeKey;
            fieldIndex = 0;
            while (true) {
                block134: {
                    block163: {
                        block159: {
                            block161: {
                                block162: {
                                    block160: {
                                        block130: {
                                            block157: {
                                                block158: {
                                                    block155: {
                                                        block156: {
                                                            block153: {
                                                                block154: {
                                                                    block151: {
                                                                        block152: {
                                                                            block149: {
                                                                                block150: {
                                                                                    block147: {
                                                                                        block148: {
                                                                                            block145: {
                                                                                                block146: {
                                                                                                    block143: {
                                                                                                        block144: {
                                                                                                            block141: {
                                                                                                                block142: {
                                                                                                                    block139: {
                                                                                                                        block140: {
                                                                                                                            block137: {
                                                                                                                                block138: {
                                                                                                                                    block135: {
                                                                                                                                        block136: {
                                                                                                                                            block132: {
                                                                                                                                                block133: {
                                                                                                                                                    block131: {
                                                                                                                                                        key = null;
                                                                                                                                                        fieldDeser = null;
                                                                                                                                                        fieldInfo = null;
                                                                                                                                                        fieldClass = null;
                                                                                                                                                        feildAnnotation = null;
                                                                                                                                                        customDeserilizer = false;
                                                                                                                                                        if (fieldIndex < this.sortedFieldDeserializers.length) {
                                                                                                                                                            fieldDeser = this.sortedFieldDeserializers[fieldIndex];
                                                                                                                                                            fieldInfo = fieldDeser.fieldInfo;
                                                                                                                                                            fieldClass = fieldInfo.fieldClass;
                                                                                                                                                            feildAnnotation = fieldInfo.getAnnotation();
                                                                                                                                                            if (feildAnnotation != null && fieldDeser instanceof DefaultFieldDeserializer) {
                                                                                                                                                                customDeserilizer = ((DefaultFieldDeserializer)fieldDeser).customDeserilizer;
                                                                                                                                                            }
                                                                                                                                                        }
                                                                                                                                                        matchField = false;
                                                                                                                                                        valueParsed = false;
                                                                                                                                                        fieldValue = null;
                                                                                                                                                        if (fieldDeser == null) break block130;
                                                                                                                                                        name_chars = fieldInfo.name_chars;
                                                                                                                                                        if (!customDeserilizer || !lexer.matchField(name_chars)) break block131;
                                                                                                                                                        matchField = true;
                                                                                                                                                        break block130;
                                                                                                                                                    }
                                                                                                                                                    if (fieldClass != Integer.TYPE && fieldClass != Integer.class) break block132;
                                                                                                                                                    fieldValue = lexer.scanFieldInt(name_chars);
                                                                                                                                                    if (lexer.matchStat <= 0) break block133;
                                                                                                                                                    matchField = true;
                                                                                                                                                    valueParsed = true;
                                                                                                                                                    break block130;
                                                                                                                                                }
                                                                                                                                                if (lexer.matchStat != -2) break block130;
                                                                                                                                                break block134;
                                                                                                                                            }
                                                                                                                                            if (fieldClass != Long.TYPE && fieldClass != Long.class) break block135;
                                                                                                                                            fieldValue = lexer.scanFieldLong(name_chars);
                                                                                                                                            if (lexer.matchStat <= 0) break block136;
                                                                                                                                            matchField = true;
                                                                                                                                            valueParsed = true;
                                                                                                                                            break block130;
                                                                                                                                        }
                                                                                                                                        if (lexer.matchStat != -2) break block130;
                                                                                                                                        break block134;
                                                                                                                                    }
                                                                                                                                    if (fieldClass != String.class) break block137;
                                                                                                                                    fieldValue = lexer.scanFieldString(name_chars);
                                                                                                                                    if (lexer.matchStat <= 0) break block138;
                                                                                                                                    matchField = true;
                                                                                                                                    valueParsed = true;
                                                                                                                                    break block130;
                                                                                                                                }
                                                                                                                                if (lexer.matchStat != -2) break block130;
                                                                                                                                break block134;
                                                                                                                            }
                                                                                                                            if (fieldClass != Date.class || fieldInfo.format != null) break block139;
                                                                                                                            fieldValue = lexer.scanFieldDate(name_chars);
                                                                                                                            if (lexer.matchStat <= 0) break block140;
                                                                                                                            matchField = true;
                                                                                                                            valueParsed = true;
                                                                                                                            break block130;
                                                                                                                        }
                                                                                                                        if (lexer.matchStat != -2) break block130;
                                                                                                                        break block134;
                                                                                                                    }
                                                                                                                    if (fieldClass != BigDecimal.class) break block141;
                                                                                                                    fieldValue = lexer.scanFieldDecimal(name_chars);
                                                                                                                    if (lexer.matchStat <= 0) break block142;
                                                                                                                    matchField = true;
                                                                                                                    valueParsed = true;
                                                                                                                    break block130;
                                                                                                                }
                                                                                                                if (lexer.matchStat != -2) break block130;
                                                                                                                break block134;
                                                                                                            }
                                                                                                            if (fieldClass != BigInteger.class) break block143;
                                                                                                            fieldValue = lexer.scanFieldBigInteger(name_chars);
                                                                                                            if (lexer.matchStat <= 0) break block144;
                                                                                                            matchField = true;
                                                                                                            valueParsed = true;
                                                                                                            break block130;
                                                                                                        }
                                                                                                        if (lexer.matchStat != -2) break block130;
                                                                                                        break block134;
                                                                                                    }
                                                                                                    if (fieldClass != Boolean.TYPE && fieldClass != Boolean.class) break block145;
                                                                                                    fieldValue = lexer.scanFieldBoolean(name_chars);
                                                                                                    if (lexer.matchStat <= 0) break block146;
                                                                                                    matchField = true;
                                                                                                    valueParsed = true;
                                                                                                    break block130;
                                                                                                }
                                                                                                if (lexer.matchStat != -2) break block130;
                                                                                                break block134;
                                                                                            }
                                                                                            if (fieldClass != Float.TYPE && fieldClass != Float.class) break block147;
                                                                                            fieldValue = Float.valueOf(lexer.scanFieldFloat(name_chars));
                                                                                            if (lexer.matchStat <= 0) break block148;
                                                                                            matchField = true;
                                                                                            valueParsed = true;
                                                                                            break block130;
                                                                                        }
                                                                                        if (lexer.matchStat != -2) break block130;
                                                                                        break block134;
                                                                                    }
                                                                                    if (fieldClass != Double.TYPE && fieldClass != Double.class) break block149;
                                                                                    fieldValue = lexer.scanFieldDouble(name_chars);
                                                                                    if (lexer.matchStat <= 0) break block150;
                                                                                    matchField = true;
                                                                                    valueParsed = true;
                                                                                    break block130;
                                                                                }
                                                                                if (lexer.matchStat != -2) break block130;
                                                                                break block134;
                                                                            }
                                                                            if (!fieldClass.isEnum() || !(parser.getConfig().getDeserializer(fieldClass) instanceof EnumDeserializer) || feildAnnotation != null && feildAnnotation.deserializeUsing() != Void.class) break block151;
                                                                            if (!(fieldDeser instanceof DefaultFieldDeserializer)) break block130;
                                                                            fieldValueDeserilizer = ((DefaultFieldDeserializer)fieldDeser).fieldValueDeserilizer;
                                                                            fieldValue = this.scanEnum(lexer, name_chars, fieldValueDeserilizer);
                                                                            if (lexer.matchStat <= 0) break block152;
                                                                            matchField = true;
                                                                            valueParsed = true;
                                                                            break block130;
                                                                        }
                                                                        if (lexer.matchStat != -2) break block130;
                                                                        break block134;
                                                                    }
                                                                    if (fieldClass != int[].class) break block153;
                                                                    fieldValue = lexer.scanFieldIntArray(name_chars);
                                                                    if (lexer.matchStat <= 0) break block154;
                                                                    matchField = true;
                                                                    valueParsed = true;
                                                                    break block130;
                                                                }
                                                                if (lexer.matchStat != -2) break block130;
                                                                break block134;
                                                            }
                                                            if (fieldClass != float[].class) break block155;
                                                            fieldValue = lexer.scanFieldFloatArray(name_chars);
                                                            if (lexer.matchStat <= 0) break block156;
                                                            matchField = true;
                                                            valueParsed = true;
                                                            break block130;
                                                        }
                                                        if (lexer.matchStat != -2) break block130;
                                                        break block134;
                                                    }
                                                    if (fieldClass != float[][].class) break block157;
                                                    fieldValue = lexer.scanFieldFloatArray2(name_chars);
                                                    if (lexer.matchStat <= 0) break block158;
                                                    matchField = true;
                                                    valueParsed = true;
                                                    break block130;
                                                }
                                                if (lexer.matchStat != -2) break block130;
                                                break block134;
                                            }
                                            if (!lexer.matchField(name_chars)) break block134;
                                            matchField = true;
                                        }
                                        if (matchField) break block159;
                                        key = lexer.scanSymbol(parser.symbolTable);
                                        if (key != null) break block160;
                                        token = lexer.token();
                                        if (token == 13) {
                                            lexer.nextToken(16);
                                            break;
                                        }
                                        if (token == 16 && lexer.isEnabled(Feature.AllowArbitraryCommas)) break block134;
                                    }
                                    if ("$ref" == key && context != null) {
                                        lexer.nextTokenWithColon(4);
                                        token = lexer.token();
                                        if (token == 4) {
                                            ref = lexer.stringVal();
                                            if ("@".equals(ref)) {
                                                object = context.object;
                                            } else if ("..".equals(ref)) {
                                                parentContext = context.parent;
                                                if (parentContext.object != null) {
                                                    object = parentContext.object;
                                                } else {
                                                    parser.addResolveTask(new DefaultJSONParser.ResolveTask(parentContext, (String)ref));
                                                    parser.resolveStatus = 1;
                                                }
                                            } else if ("$".equals(ref)) {
                                                rootContext = context;
                                                while (rootContext.parent != null) {
                                                    rootContext = rootContext.parent;
                                                }
                                                if (rootContext.object != null) {
                                                    object = rootContext.object;
                                                } else {
                                                    parser.addResolveTask(new DefaultJSONParser.ResolveTask(rootContext, (String)ref));
                                                    parser.resolveStatus = 1;
                                                }
                                            } else {
                                                if (ref.indexOf(92) > 0) {
                                                    buf = new StringBuilder();
                                                    for (i = 0; i < ref.length(); ++i) {
                                                        ch = ref.charAt(i);
                                                        if (ch == '\\') {
                                                            ch = ref.charAt(++i);
                                                        }
                                                        buf.append(ch);
                                                    }
                                                    ref = buf.toString();
                                                }
                                                if ((refObj = parser.resolveReference((String)ref)) != null) {
                                                    object = refObj;
                                                } else {
                                                    parser.addResolveTask(new DefaultJSONParser.ResolveTask(context, (String)ref));
                                                    parser.resolveStatus = 1;
                                                }
                                            }
                                        } else {
                                            throw new JSONException("illegal ref, " + JSONToken.name((int)token));
                                        }
                                        lexer.nextToken(13);
                                        if (lexer.token() != 13) {
                                            throw new JSONException("illegal ref");
                                        }
                                        lexer.nextToken(16);
                                        parser.setContext(context, object, fieldName);
                                        ref = object;
                                        return (T)ref;
                                    }
                                    if ((typeKey == null || !typeKey.equals(key)) && JSON.DEFAULT_TYPE_KEY != key) break block159;
                                    lexer.nextTokenWithColon(4);
                                    if (lexer.token() != 4) break block161;
                                    typeName = lexer.stringVal();
                                    lexer.nextToken(16);
                                    if (!typeName.equals(this.beanInfo.typeName) && !parser.isEnabled(Feature.IgnoreAutoType)) break block162;
                                    if (lexer.token() == 13) {
                                        lexer.nextToken();
                                        break;
                                    }
                                    break block134;
                                }
                                deserializer = this.getSeeAlso(config, this.beanInfo, typeName);
                                userType = null;
                                if (deserializer == null) {
                                    expectClass = TypeUtils.getClass((Type)type);
                                    userType = config.checkAutoType(typeName, expectClass, lexer.getFeatures());
                                    deserializer = parser.getConfig().getDeserializer(userType);
                                }
                                typedObject = deserializer.deserialze(parser, userType, fieldName);
                                if (deserializer instanceof JavaBeanDeserializer) {
                                    javaBeanDeserializer = deserializer;
                                    if (typeKey != null) {
                                        typeKeyFieldDeser = javaBeanDeserializer.getFieldDeserializer(typeKey);
                                        typeKeyFieldDeser.setValue(typedObject, typeName);
                                    }
                                }
                                var28_68 = typedObject;
                                return (T)var28_68;
                            }
                            throw new JSONException("syntax error");
                        }
                        if (object == null && fieldValues == null) {
                            object = this.createInstance(parser, type);
                            if (object == null) {
                                fieldValues = new HashMap<String, Integer>(this.fieldDeserializers.length);
                            }
                            childContext = parser.setContext(context, object, fieldName);
                            if (setFlags == null) {
                                setFlags = new int[this.fieldDeserializers.length / 32 + 1];
                            }
                        }
                        if (!matchField) break block163;
                        if (!valueParsed) {
                            fieldDeser.parseField(parser, object, type, fieldValues);
                        } else {
                            if (object == null) {
                                fieldValues.put(fieldInfo.name, (Integer)fieldValue);
                            } else if (fieldValue == null) {
                                if (fieldClass != Integer.TYPE && fieldClass != Long.TYPE && fieldClass != Float.TYPE && fieldClass != Double.TYPE && fieldClass != Boolean.TYPE) {
                                    fieldDeser.setValue(object, fieldValue);
                                }
                            } else {
                                fieldDeser.setValue(object, fieldValue);
                            }
                            if (setFlags != null) {
                                flagIndex = fieldIndex / 32;
                                bitIndex = fieldIndex % 32;
                                v1 = flagIndex;
                                setFlags[v1] = setFlags[v1] | 1 >> bitIndex;
                            }
                            if (lexer.matchStat == 4) {
                                break;
                            }
                        }
                        ** GOTO lbl351
                    }
                    match = this.parseField(parser, key, object, type, fieldValues, setFlags);
                    if (!match) {
                        if (lexer.token() == 13) {
                            lexer.nextToken();
                            break;
                        }
                    } else {
                        if (lexer.token() == 17) {
                            throw new JSONException("syntax error, unexpect token ':'");
                        }
lbl351:
                        // 4 sources

                        if (lexer.token() != 16) {
                            if (lexer.token() == 13) {
                                lexer.nextToken(16);
                                break;
                            }
                            if (lexer.token() == 18 || lexer.token() == 1) {
                                throw new JSONException("syntax error, unexpect token " + JSONToken.name((int)lexer.token()));
                            }
                        }
                    }
                }
                ++fieldIndex;
            }
            if (object == null) {
                if (fieldValues == null) {
                    object = this.createInstance(parser, type);
                    if (childContext == null) {
                        childContext = parser.setContext(context, object, fieldName);
                    }
                    fieldIndex = object;
                    return (T)fieldIndex;
                }
                paramNames = this.beanInfo.creatorConstructorParameters;
                if (paramNames != null) {
                    params = new Object[paramNames.length];
                    for (i = 0; i < paramNames.length; ++i) {
                        paramName = paramNames[i];
                        param /* !! */  = fieldValues.remove(paramName);
                        if (param /* !! */  == null) {
                            fieldType = this.beanInfo.creatorConstructorParameterTypes[i];
                            fieldInfo = this.beanInfo.fields[i];
                            if (fieldType == Byte.TYPE) {
                                param /* !! */  = (byte)0;
                            } else if (fieldType == Short.TYPE) {
                                param /* !! */  = (short)0;
                            } else if (fieldType == Integer.TYPE) {
                                param /* !! */  = 0;
                            } else if (fieldType == Long.TYPE) {
                                param /* !! */  = 0L;
                            } else if (fieldType == Float.TYPE) {
                                param /* !! */  = Float.valueOf(0.0f);
                            } else if (fieldType == Double.TYPE) {
                                param /* !! */  = 0.0;
                            } else if (fieldType == Boolean.TYPE) {
                                param /* !! */  = Boolean.FALSE;
                            } else if (fieldType == String.class && (fieldInfo.parserFeatures & Feature.InitStringFieldAsEmpty.mask) != 0) {
                                param /* !! */  = "";
                            }
                        }
                        params[i] = param /* !! */ ;
                    }
                } else {
                    fieldInfoList = this.beanInfo.fields;
                    size = fieldInfoList.length;
                    params = new Object[size];
                    for (i = 0; i < size; ++i) {
                        fieldInfo = fieldInfoList[i];
                        param /* !! */  = fieldValues.get(fieldInfo.name);
                        if (param /* !! */  == null) {
                            fieldType = fieldInfo.fieldType;
                            if (fieldType == Byte.TYPE) {
                                param /* !! */  = (byte)0;
                            } else if (fieldType == Short.TYPE) {
                                param /* !! */  = (short)0;
                            } else if (fieldType == Integer.TYPE) {
                                param /* !! */  = 0;
                            } else if (fieldType == Long.TYPE) {
                                param /* !! */  = 0L;
                            } else if (fieldType == Float.TYPE) {
                                param /* !! */  = Float.valueOf(0.0f);
                            } else if (fieldType == Double.TYPE) {
                                param /* !! */  = 0.0;
                            } else if (fieldType == Boolean.TYPE) {
                                param /* !! */  = Boolean.FALSE;
                            } else if (fieldType == String.class && (fieldInfo.parserFeatures & Feature.InitStringFieldAsEmpty.mask) != 0) {
                                param /* !! */  = "";
                            }
                        }
                        params[i] = param /* !! */ ;
                    }
                }
                if (this.beanInfo.creatorConstructor != null) {
                    try {
                        object = this.beanInfo.creatorConstructor.newInstance(params);
                    }
                    catch (Exception e) {
                        throw new JSONException("create instance error, " + paramNames + ", " + this.beanInfo.creatorConstructor.toGenericString(), (Throwable)e);
                    }
                    if (paramNames != null) {
                        for (Map.Entry<K, V> entry : fieldValues.entrySet()) {
                            fieldDeserializer = this.getFieldDeserializer((String)entry.getKey());
                            if (fieldDeserializer == null) continue;
                            fieldDeserializer.setValue(object, entry.getValue());
                        }
                    }
                } else if (this.beanInfo.factoryMethod != null) {
                    try {
                        object = this.beanInfo.factoryMethod.invoke(null, params);
                    }
                    catch (Exception e) {
                        throw new JSONException("create factory method error, " + this.beanInfo.factoryMethod.toString(), (Throwable)e);
                    }
                }
                childContext.object = object;
            }
            if ((buildMethod = this.beanInfo.buildMethod) == null) {
                params = object;
                return (T)params;
            }
            try {
                builtObj = buildMethod.invoke(object, new Object[0]);
            }
            catch (Exception e) {
                throw new JSONException("build object error", (Throwable)e);
            }
            var16_37 = builtObj;
            return (T)var16_37;
        }
        finally {
            if (childContext != null) {
                childContext.object = object;
            }
            parser.setContext(context);
        }
    }

    protected Enum scanEnum(JSONLexerBase lexer, char[] name_chars, ObjectDeserializer fieldValueDeserilizer) {
        EnumDeserializer enumDeserializer = null;
        if (fieldValueDeserilizer instanceof EnumDeserializer) {
            enumDeserializer = (EnumDeserializer)fieldValueDeserilizer;
        }
        if (enumDeserializer == null) {
            lexer.matchStat = -1;
            return null;
        }
        long enumNameHashCode = lexer.scanFieldSymbol(name_chars);
        if (lexer.matchStat > 0) {
            return enumDeserializer.getEnumByHashCode(enumNameHashCode);
        }
        return null;
    }

    public boolean parseField(DefaultJSONParser parser, String key, Object object, Type objectType, Map<String, Object> fieldValues) {
        return this.parseField(parser, key, object, objectType, fieldValues, null);
    }

    public boolean parseField(DefaultJSONParser parser, String key, Object object, Type objectType, Map<String, Object> fieldValues, int[] setFlags) {
        int n;
        JSONLexer lexer = parser.lexer;
        int disableFieldSmartMatchMask = Feature.DisableFieldSmartMatch.mask;
        FieldDeserializer fieldDeserializer = lexer.isEnabled(disableFieldSmartMatchMask) || (this.beanInfo.parserFeatures & disableFieldSmartMatchMask) != 0 ? this.getFieldDeserializer(key) : this.smartMatch(key, setFlags);
        int mask = Feature.SupportNonPublicField.mask;
        if (fieldDeserializer == null && (lexer.isEnabled(mask) || (this.beanInfo.parserFeatures & mask) != 0)) {
            Object v;
            if (this.extraFieldDeserializers == null) {
                ConcurrentHashMap<String, Object> concurrentHashMap = new ConcurrentHashMap<String, Object>(1, 0.75f, 1);
                for (Class<?> c = this.clazz; c != null && c != Object.class; c = c.getSuperclass()) {
                    Field[] fields;
                    for (Field field : fields = c.getDeclaredFields()) {
                        int fieldModifiers;
                        String fieldName = field.getName();
                        if (this.getFieldDeserializer(fieldName) != null || ((fieldModifiers = field.getModifiers()) & 0x10) != 0 || (fieldModifiers & 8) != 0) continue;
                        concurrentHashMap.put(fieldName, field);
                    }
                }
                this.extraFieldDeserializers = concurrentHashMap;
            }
            if ((v = this.extraFieldDeserializers.get(key)) != null) {
                if (v instanceof FieldDeserializer) {
                    fieldDeserializer = (FieldDeserializer)v;
                } else {
                    Field field = (Field)v;
                    field.setAccessible(true);
                    FieldInfo fieldInfo = new FieldInfo(key, field.getDeclaringClass(), field.getType(), field.getGenericType(), field, 0, 0, 0);
                    fieldDeserializer = new DefaultFieldDeserializer(parser.getConfig(), this.clazz, fieldInfo);
                    this.extraFieldDeserializers.put(key, fieldDeserializer);
                }
            }
        }
        if (fieldDeserializer == null) {
            if (!lexer.isEnabled(Feature.IgnoreNotMatch)) {
                throw new JSONException("setter not found, class " + this.clazz.getName() + ", property " + key);
            }
            for (FieldDeserializer fieldDeser : this.sortedFieldDeserializers) {
                FieldInfo fieldInfo = fieldDeser.fieldInfo;
                if (!fieldInfo.unwrapped || !(fieldDeser instanceof DefaultFieldDeserializer)) continue;
                if (fieldInfo.field != null) {
                    JavaBeanDeserializer javaBeanFieldValueDeserializer;
                    DefaultFieldDeserializer defaultFieldDeserializer = (DefaultFieldDeserializer)fieldDeser;
                    ObjectDeserializer fieldValueDeser = defaultFieldDeserializer.getFieldValueDeserilizer(parser.getConfig());
                    if (fieldValueDeser instanceof JavaBeanDeserializer) {
                        javaBeanFieldValueDeserializer = (JavaBeanDeserializer)fieldValueDeser;
                        FieldDeserializer unwrappedFieldDeser = javaBeanFieldValueDeserializer.getFieldDeserializer(key);
                        if (unwrappedFieldDeser == null) continue;
                        try {
                            Object fieldObject = fieldInfo.field.get(object);
                            if (fieldObject == null) {
                                fieldObject = ((JavaBeanDeserializer)fieldValueDeser).createInstance(parser, fieldInfo.fieldType);
                                fieldDeser.setValue(object, fieldObject);
                            }
                            lexer.nextTokenWithColon(defaultFieldDeserializer.getFastMatchToken());
                            unwrappedFieldDeser.parseField(parser, fieldObject, objectType, fieldValues);
                            return true;
                        }
                        catch (Exception e) {
                            throw new JSONException("parse unwrapped field error.", (Throwable)e);
                        }
                    }
                    if (!(fieldValueDeser instanceof MapDeserializer)) continue;
                    javaBeanFieldValueDeserializer = (MapDeserializer)fieldValueDeser;
                    try {
                        Map fieldObject = (Map)fieldInfo.field.get(object);
                        if (fieldObject == null) {
                            fieldObject = javaBeanFieldValueDeserializer.createMap(fieldInfo.fieldType);
                            fieldDeser.setValue(object, (Object)fieldObject);
                        }
                        lexer.nextTokenWithColon();
                        Object fieldValue = parser.parse(key);
                        fieldObject.put(key, fieldValue);
                    }
                    catch (Exception e) {
                        throw new JSONException("parse unwrapped field error.", (Throwable)e);
                    }
                    return true;
                }
                if (fieldInfo.method.getParameterTypes().length != 2) continue;
                lexer.nextTokenWithColon();
                Object fieldValue = parser.parse(key);
                try {
                    fieldInfo.method.invoke(object, key, fieldValue);
                }
                catch (Exception e) {
                    throw new JSONException("parse unwrapped field error.", (Throwable)e);
                }
                return true;
            }
            parser.parseExtra(object, key);
            return false;
        }
        int n2 = -1;
        for (int i = 0; i < this.sortedFieldDeserializers.length; ++i) {
            if (this.sortedFieldDeserializers[i] != fieldDeserializer) continue;
            n = i;
            break;
        }
        if (n != -1 && setFlags != null && key.startsWith("_") && JavaBeanDeserializer.isSetFlag(n, setFlags)) {
            parser.parseExtra(object, key);
            return false;
        }
        lexer.nextTokenWithColon(fieldDeserializer.getFastMatchToken());
        fieldDeserializer.parseField(parser, object, objectType, fieldValues);
        return true;
    }

    public FieldDeserializer smartMatch(String key) {
        return this.smartMatch(key, null);
    }

    public FieldDeserializer smartMatch(String key, int[] setFlags) {
        if (key == null) {
            return null;
        }
        FieldDeserializer fieldDeserializer = this.getFieldDeserializer(key, setFlags);
        if (fieldDeserializer == null) {
            long smartKeyHash = TypeUtils.fnv1a_64_lower((String)key);
            if (this.smartMatchHashArray == null) {
                long[] hashArray = new long[this.sortedFieldDeserializers.length];
                for (int i = 0; i < this.sortedFieldDeserializers.length; ++i) {
                    hashArray[i] = TypeUtils.fnv1a_64_lower((String)this.sortedFieldDeserializers[i].fieldInfo.name);
                }
                Arrays.sort(hashArray);
                this.smartMatchHashArray = hashArray;
            }
            int pos = Arrays.binarySearch(this.smartMatchHashArray, smartKeyHash);
            boolean is = false;
            if (pos < 0 && (is = key.startsWith("is"))) {
                smartKeyHash = TypeUtils.fnv1a_64_lower((String)key.substring(2));
                pos = Arrays.binarySearch(this.smartMatchHashArray, smartKeyHash);
            }
            if (pos >= 0) {
                short deserIndex;
                if (this.smartMatchHashArrayMapping == null) {
                    short[] mapping = new short[this.smartMatchHashArray.length];
                    Arrays.fill(mapping, (short)-1);
                    for (int i = 0; i < this.sortedFieldDeserializers.length; ++i) {
                        int p = Arrays.binarySearch(this.smartMatchHashArray, TypeUtils.fnv1a_64_lower((String)this.sortedFieldDeserializers[i].fieldInfo.name));
                        if (p < 0) continue;
                        mapping[p] = (short)i;
                    }
                    this.smartMatchHashArrayMapping = mapping;
                }
                if ((deserIndex = this.smartMatchHashArrayMapping[pos]) != -1 && !JavaBeanDeserializer.isSetFlag(deserIndex, setFlags)) {
                    fieldDeserializer = this.sortedFieldDeserializers[deserIndex];
                }
            }
            if (fieldDeserializer != null) {
                FieldInfo fieldInfo = fieldDeserializer.fieldInfo;
                if ((fieldInfo.parserFeatures & Feature.DisableFieldSmartMatch.mask) != 0) {
                    return null;
                }
                Class fieldClass = fieldInfo.fieldClass;
                if (is && fieldClass != Boolean.TYPE && fieldClass != Boolean.class) {
                    fieldDeserializer = null;
                }
            }
        }
        return fieldDeserializer;
    }

    public int getFastMatchToken() {
        return 12;
    }

    public Object createInstance(Map<String, Object> map, ParserConfig config) throws IllegalArgumentException, IllegalAccessException, InvocationTargetException {
        Object object = null;
        if (this.beanInfo.creatorConstructor == null && this.beanInfo.factoryMethod == null) {
            object = this.createInstance(null, this.clazz);
            for (Map.Entry<String, Object> entry : map.entrySet()) {
                String key = entry.getKey();
                Object value = entry.getValue();
                FieldDeserializer fieldDeser = this.smartMatch(key);
                if (fieldDeser == null) continue;
                FieldInfo fieldInfo = fieldDeser.fieldInfo;
                Type paramType = fieldInfo.fieldType;
                String format = fieldInfo.format;
                value = format != null && paramType == Date.class ? TypeUtils.castToDate((Object)value, (String)format) : TypeUtils.cast((Object)value, (Type)paramType, (ParserConfig)config);
                fieldDeser.setValue(object, value);
            }
            if (this.beanInfo.buildMethod != null) {
                Object builtObj;
                try {
                    builtObj = this.beanInfo.buildMethod.invoke(object, new Object[0]);
                }
                catch (Exception e) {
                    throw new JSONException("build object error", (Throwable)e);
                }
                return builtObj;
            }
            return object;
        }
        FieldInfo[] fieldInfoList = this.beanInfo.fields;
        int size = fieldInfoList.length;
        Object[] params = new Object[size];
        HashMap<String, Integer> missFields = null;
        for (int i = 0; i < size; ++i) {
            FieldInfo fieldInfo = fieldInfoList[i];
            Object param = map.get(fieldInfo.name);
            if (param == null) {
                Class fieldClass = fieldInfo.fieldClass;
                if (fieldClass == Integer.TYPE) {
                    param = 0;
                } else if (fieldClass == Long.TYPE) {
                    param = 0L;
                } else if (fieldClass == Short.TYPE) {
                    param = (short)0;
                } else if (fieldClass == Byte.TYPE) {
                    param = (byte)0;
                } else if (fieldClass == Float.TYPE) {
                    param = Float.valueOf(0.0f);
                } else if (fieldClass == Double.TYPE) {
                    param = 0.0;
                } else if (fieldClass == Character.TYPE) {
                    param = Character.valueOf('0');
                } else if (fieldClass == Boolean.TYPE) {
                    param = false;
                }
                if (missFields == null) {
                    missFields = new HashMap<String, Integer>();
                }
                missFields.put(fieldInfo.name, i);
            }
            params[i] = param;
        }
        if (missFields != null) {
            for (Map.Entry<String, Object> entry : map.entrySet()) {
                Integer index;
                String key = entry.getKey();
                Object value = entry.getValue();
                FieldDeserializer fieldDeser = this.smartMatch(key);
                if (fieldDeser == null || (index = (Integer)missFields.get(fieldDeser.fieldInfo.name)) == null) continue;
                params[index.intValue()] = value;
            }
        }
        if (this.beanInfo.creatorConstructor != null) {
            try {
                object = this.beanInfo.creatorConstructor.newInstance(params);
            }
            catch (Exception e) {
                throw new JSONException("create instance error, " + this.beanInfo.creatorConstructor.toGenericString(), (Throwable)e);
            }
        }
        if (this.beanInfo.factoryMethod != null) {
            try {
                object = this.beanInfo.factoryMethod.invoke(null, params);
            }
            catch (Exception e) {
                throw new JSONException("create factory method error, " + this.beanInfo.factoryMethod.toString(), (Throwable)e);
            }
        }
        return object;
    }

    public Type getFieldType(int ordinal) {
        return this.sortedFieldDeserializers[ordinal].fieldInfo.fieldType;
    }

    protected Object parseRest(DefaultJSONParser parser, Type type, Object fieldName, Object instance, int features) {
        return this.parseRest(parser, type, fieldName, instance, features, new int[0]);
    }

    protected Object parseRest(DefaultJSONParser parser, Type type, Object fieldName, Object instance, int features, int[] setFlags) {
        Object value = this.deserialze(parser, type, fieldName, instance, features, setFlags);
        return value;
    }

    protected JavaBeanDeserializer getSeeAlso(ParserConfig config, JavaBeanInfo beanInfo, String typeName) {
        if (beanInfo.jsonType == null) {
            return null;
        }
        for (Class seeAlsoClass : beanInfo.jsonType.seeAlso()) {
            ObjectDeserializer seeAlsoDeser = config.getDeserializer(seeAlsoClass);
            if (!(seeAlsoDeser instanceof JavaBeanDeserializer)) continue;
            JavaBeanDeserializer seeAlsoJavaBeanDeser = (JavaBeanDeserializer)seeAlsoDeser;
            JavaBeanInfo subBeanInfo = seeAlsoJavaBeanDeser.beanInfo;
            if (subBeanInfo.typeName.equals(typeName)) {
                return seeAlsoJavaBeanDeser;
            }
            JavaBeanDeserializer subSeeAlso = this.getSeeAlso(config, subBeanInfo, typeName);
            if (subSeeAlso == null) continue;
            return subSeeAlso;
        }
        return null;
    }

    protected static void parseArray(Collection collection, ObjectDeserializer deser, DefaultJSONParser parser, Type type, Object fieldName) {
        char ch;
        JSONLexerBase lexer = (JSONLexerBase)parser.lexer;
        int token = lexer.token();
        if (token == 8) {
            lexer.nextToken(16);
            token = lexer.token();
            return;
        }
        if (token != 14) {
            parser.throwException(token);
        }
        if ((ch = lexer.getCurrent()) == '[') {
            lexer.next();
            lexer.setToken(14);
        } else {
            lexer.nextToken(14);
        }
        if (lexer.token() == 15) {
            lexer.nextToken();
            return;
        }
        int index = 0;
        while (true) {
            Object item = deser.deserialze(parser, type, (Object)index);
            collection.add(item);
            ++index;
            if (lexer.token() != 16) break;
            ch = lexer.getCurrent();
            if (ch == '[') {
                lexer.next();
                lexer.setToken(14);
                continue;
            }
            lexer.nextToken(14);
        }
        token = lexer.token();
        if (token != 15) {
            parser.throwException(token);
        }
        if ((ch = lexer.getCurrent()) == ',') {
            lexer.next();
            lexer.setToken(16);
        } else {
            lexer.nextToken(16);
        }
    }
}
