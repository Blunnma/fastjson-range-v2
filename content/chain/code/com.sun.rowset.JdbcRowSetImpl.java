package com.sun.rowset;

import com.sun.rowset.JdbcRowSetResourceBundle;
import java.io.IOException;
import java.io.InputStream;
import java.io.ObjectInputStream;
import java.io.Reader;
import java.math.BigDecimal;
import java.net.URL;
import java.sql.Array;
import java.sql.Blob;
import java.sql.Clob;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.NClob;
import java.sql.ParameterMetaData;
import java.sql.PreparedStatement;
import java.sql.Ref;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.RowId;
import java.sql.SQLException;
import java.sql.SQLFeatureNotSupportedException;
import java.sql.SQLWarning;
import java.sql.SQLXML;
import java.sql.Savepoint;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.util.Calendar;
import java.util.Map;
import java.util.Vector;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import javax.sql.DataSource;
import javax.sql.RowSetMetaData;
import javax.sql.rowset.BaseRowSet;
import javax.sql.rowset.JdbcRowSet;
import javax.sql.rowset.Joinable;
import javax.sql.rowset.RowSetMetaDataImpl;
import javax.sql.rowset.RowSetWarning;

public class JdbcRowSetImpl
extends BaseRowSet
implements JdbcRowSet,
Joinable {
    private Connection conn;
    private PreparedStatement ps;
    private ResultSet rs;
    private RowSetMetaDataImpl rowsMD;
    private ResultSetMetaData resMD;
    private Vector<Integer> iMatchColumns;
    private Vector<String> strMatchColumns;
    protected transient JdbcRowSetResourceBundle resBundle;
    static final long serialVersionUID = -3591946023893483003L;

    public JdbcRowSetImpl() {
        int n;
        this.conn = null;
        this.ps = null;
        this.rs = null;
        try {
            this.resBundle = JdbcRowSetResourceBundle.getJdbcRowSetResourceBundle();
        }
        catch (IOException iOException) {
            throw new RuntimeException(iOException);
        }
        this.initParams();
        try {
            this.setShowDeleted(false);
        }
        catch (SQLException sQLException) {
            System.err.println(this.resBundle.handleGetObject("jdbcrowsetimpl.setshowdeleted").toString() + sQLException.getLocalizedMessage());
        }
        try {
            this.setQueryTimeout(0);
        }
        catch (SQLException sQLException) {
            System.err.println(this.resBundle.handleGetObject("jdbcrowsetimpl.setquerytimeout").toString() + sQLException.getLocalizedMessage());
        }
        try {
            this.setMaxRows(0);
        }
        catch (SQLException sQLException) {
            System.err.println(this.resBundle.handleGetObject("jdbcrowsetimpl.setmaxrows").toString() + sQLException.getLocalizedMessage());
        }
        try {
            this.setMaxFieldSize(0);
        }
        catch (SQLException sQLException) {
            System.err.println(this.resBundle.handleGetObject("jdbcrowsetimpl.setmaxfieldsize").toString() + sQLException.getLocalizedMessage());
        }
        try {
            this.setEscapeProcessing(true);
        }
        catch (SQLException sQLException) {
            System.err.println(this.resBundle.handleGetObject("jdbcrowsetimpl.setescapeprocessing").toString() + sQLException.getLocalizedMessage());
        }
        try {
            this.setConcurrency(1008);
        }
        catch (SQLException sQLException) {
            System.err.println(this.resBundle.handleGetObject("jdbcrowsetimpl.setconcurrency").toString() + sQLException.getLocalizedMessage());
        }
        this.setTypeMap(null);
        try {
            this.setType(1004);
        }
        catch (SQLException sQLException) {
            System.err.println(this.resBundle.handleGetObject("jdbcrowsetimpl.settype").toString() + sQLException.getLocalizedMessage());
        }
        this.setReadOnly(true);
        try {
            this.setTransactionIsolation(2);
        }
        catch (SQLException sQLException) {
            System.err.println(this.resBundle.handleGetObject("jdbcrowsetimpl.settransactionisolation").toString() + sQLException.getLocalizedMessage());
        }
        this.iMatchColumns = new Vector(10);
        for (n = 0; n < 10; ++n) {
            this.iMatchColumns.add(n, -1);
        }
        this.strMatchColumns = new Vector(10);
        for (n = 0; n < 10; ++n) {
            this.strMatchColumns.add(n, null);
        }
    }

    public JdbcRowSetImpl(Connection connection) throws SQLException {
        int n;
        this.conn = connection;
        this.ps = null;
        this.rs = null;
        try {
            this.resBundle = JdbcRowSetResourceBundle.getJdbcRowSetResourceBundle();
        }
        catch (IOException iOException) {
            throw new RuntimeException(iOException);
        }
        this.initParams();
        this.setShowDeleted(false);
        this.setQueryTimeout(0);
        this.setMaxRows(0);
        this.setMaxFieldSize(0);
        this.setParams();
        this.setReadOnly(true);
        this.setTransactionIsolation(2);
        this.setEscapeProcessing(true);
        this.setTypeMap(null);
        this.iMatchColumns = new Vector(10);
        for (n = 0; n < 10; ++n) {
            this.iMatchColumns.add(n, -1);
        }
        this.strMatchColumns = new Vector(10);
        for (n = 0; n < 10; ++n) {
            this.strMatchColumns.add(n, null);
        }
    }

    public JdbcRowSetImpl(String string, String string2, String string3) throws SQLException {
        int n;
        this.conn = null;
        this.ps = null;
        this.rs = null;
        try {
            this.resBundle = JdbcRowSetResourceBundle.getJdbcRowSetResourceBundle();
        }
        catch (IOException iOException) {
            throw new RuntimeException(iOException);
        }
        this.initParams();
        this.setUsername(string2);
        this.setPassword(string3);
        this.setUrl(string);
        this.setShowDeleted(false);
        this.setQueryTimeout(0);
        this.setMaxRows(0);
        this.setMaxFieldSize(0);
        this.setParams();
        this.setReadOnly(true);
        this.setTransactionIsolation(2);
        this.setEscapeProcessing(true);
        this.setTypeMap(null);
        this.iMatchColumns = new Vector(10);
        for (n = 0; n < 10; ++n) {
            this.iMatchColumns.add(n, -1);
        }
        this.strMatchColumns = new Vector(10);
        for (n = 0; n < 10; ++n) {
            this.strMatchColumns.add(n, null);
        }
    }

    public JdbcRowSetImpl(ResultSet resultSet) throws SQLException {
        int n;
        this.conn = null;
        this.ps = null;
        this.rs = resultSet;
        try {
            this.resBundle = JdbcRowSetResourceBundle.getJdbcRowSetResourceBundle();
        }
        catch (IOException iOException) {
            throw new RuntimeException(iOException);
        }
        this.initParams();
        this.setShowDeleted(false);
        this.setQueryTimeout(0);
        this.setMaxRows(0);
        this.setMaxFieldSize(0);
        this.setParams();
        this.setReadOnly(true);
        this.setTransactionIsolation(2);
        this.setEscapeProcessing(true);
        this.setTypeMap(null);
        this.resMD = this.rs.getMetaData();
        this.rowsMD = new RowSetMetaDataImpl();
        this.initMetaData(this.rowsMD, this.resMD);
        this.iMatchColumns = new Vector(10);
        for (n = 0; n < 10; ++n) {
            this.iMatchColumns.add(n, -1);
        }
        this.strMatchColumns = new Vector(10);
        for (n = 0; n < 10; ++n) {
            this.strMatchColumns.add(n, null);
        }
    }

    protected void initMetaData(RowSetMetaData rowSetMetaData, ResultSetMetaData resultSetMetaData) throws SQLException {
        int n = resultSetMetaData.getColumnCount();
        rowSetMetaData.setColumnCount(n);
        for (int i = 1; i <= n; ++i) {
            rowSetMetaData.setAutoIncrement(i, resultSetMetaData.isAutoIncrement(i));
            rowSetMetaData.setCaseSensitive(i, resultSetMetaData.isCaseSensitive(i));
            rowSetMetaData.setCurrency(i, resultSetMetaData.isCurrency(i));
            rowSetMetaData.setNullable(i, resultSetMetaData.isNullable(i));
            rowSetMetaData.setSigned(i, resultSetMetaData.isSigned(i));
            rowSetMetaData.setSearchable(i, resultSetMetaData.isSearchable(i));
            rowSetMetaData.setColumnDisplaySize(i, resultSetMetaData.getColumnDisplaySize(i));
            rowSetMetaData.setColumnLabel(i, resultSetMetaData.getColumnLabel(i));
            rowSetMetaData.setColumnName(i, resultSetMetaData.getColumnName(i));
            rowSetMetaData.setSchemaName(i, resultSetMetaData.getSchemaName(i));
            rowSetMetaData.setPrecision(i, resultSetMetaData.getPrecision(i));
            rowSetMetaData.setScale(i, resultSetMetaData.getScale(i));
            rowSetMetaData.setTableName(i, resultSetMetaData.getTableName(i));
            rowSetMetaData.setCatalogName(i, resultSetMetaData.getCatalogName(i));
            rowSetMetaData.setColumnType(i, resultSetMetaData.getColumnType(i));
            rowSetMetaData.setColumnTypeName(i, resultSetMetaData.getColumnTypeName(i));
        }
    }

    protected void checkState() throws SQLException {
        if (this.conn == null && this.ps == null && this.rs == null) {
            throw new SQLException(this.resBundle.handleGetObject("jdbcrowsetimpl.invalstate").toString());
        }
    }

    @Override
    public void execute() throws SQLException {
        this.prepare();
        this.setProperties(this.ps);
        this.decodeParams(this.getParams(), this.ps);
        this.rs = this.ps.executeQuery();
        this.notifyRowSetChanged();
    }

    protected void setProperties(PreparedStatement preparedStatement) throws SQLException {
        try {
            preparedStatement.setEscapeProcessing(this.getEscapeProcessing());
        }
        catch (SQLException sQLException) {
            System.err.println(this.resBundle.handleGetObject("jdbcrowsetimpl.setescapeprocessing").toString() + sQLException.getLocalizedMessage());
        }
        try {
            preparedStatement.setMaxFieldSize(this.getMaxFieldSize());
        }
        catch (SQLException sQLException) {
            System.err.println(this.resBundle.handleGetObject("jdbcrowsetimpl.setmaxfieldsize").toString() + sQLException.getLocalizedMessage());
        }
        try {
            preparedStatement.setMaxRows(this.getMaxRows());
        }
        catch (SQLException sQLException) {
            System.err.println(this.resBundle.handleGetObject("jdbcrowsetimpl.setmaxrows").toString() + sQLException.getLocalizedMessage());
        }
        try {
            preparedStatement.setQueryTimeout(this.getQueryTimeout());
        }
        catch (SQLException sQLException) {
            System.err.println(this.resBundle.handleGetObject("jdbcrowsetimpl.setquerytimeout").toString() + sQLException.getLocalizedMessage());
        }
    }

    private Connection connect() throws SQLException {
        if (this.conn != null) {
            return this.conn;
        }
        if (this.getDataSourceName() != null) {
            try {
                InitialContext initialContext = new InitialContext();
                DataSource dataSource = (DataSource)initialContext.lookup(this.getDataSourceName());
                if (this.getUsername() != null && !this.getUsername().equals("")) {
                    return dataSource.getConnection(this.getUsername(), this.getPassword());
                }
                return dataSource.getConnection();
            }
            catch (NamingException namingException) {
                throw new SQLException(this.resBundle.handleGetObject("jdbcrowsetimpl.connect").toString());
            }
        }
        if (this.getUrl() != null) {
            return DriverManager.getConnection(this.getUrl(), this.getUsername(), this.getPassword());
        }
        return null;
    }

    protected PreparedStatement prepare() throws SQLException {
        this.conn = this.connect();
        try {
            Map<String, Class<?>> map = this.getTypeMap();
            if (map != null) {
                this.conn.setTypeMap(map);
            }
            this.ps = this.conn.prepareStatement(this.getCommand(), 1004, 1008);
        }
        catch (SQLException sQLException) {
            System.err.println(this.resBundle.handleGetObject("jdbcrowsetimpl.prepare").toString() + sQLException.getLocalizedMessage());
            if (this.ps != null) {
                this.ps.close();
            }
            if (this.conn != null) {
                this.conn.close();
            }
            throw new SQLException(sQLException.getMessage());
        }
        return this.ps;
    }

    private void decodeParams(Object[] objectArray, PreparedStatement preparedStatement) throws SQLException {
        Object[] objectArray2 = null;
        for (int i = 0; i < objectArray.length; ++i) {
            if (objectArray[i] instanceof Object[]) {
                objectArray2 = (Object[])objectArray[i];
                if (objectArray2.length == 2) {
                    if (objectArray2[0] == null) {
                        preparedStatement.setNull(i + 1, (Integer)objectArray2[1]);
                        continue;
                    }
                    if (objectArray2[0] instanceof Date || objectArray2[0] instanceof Time || objectArray2[0] instanceof Timestamp) {
                        System.err.println(this.resBundle.handleGetObject("jdbcrowsetimpl.detecteddate"));
                        if (objectArray2[1] instanceof Calendar) {
                            System.err.println(this.resBundle.handleGetObject("jdbcrowsetimpl.detectedcalendar"));
                            preparedStatement.setDate(i + 1, (Date)objectArray2[0], (Calendar)objectArray2[1]);
                            continue;
                        }
                        throw new SQLException(this.resBundle.handleGetObject("jdbcrowsetimpl.paramtype").toString());
                    }
                    if (objectArray2[0] instanceof Reader) {
                        preparedStatement.setCharacterStream(i + 1, (Reader)objectArray2[0], (Integer)objectArray2[1]);
                        continue;
                    }
                    if (!(objectArray2[1] instanceof Integer)) continue;
                    preparedStatement.setObject(i + 1, objectArray2[0], (Integer)objectArray2[1]);
                    continue;
                }
                if (objectArray2.length == 3) {
                    if (objectArray2[0] == null) {
                        preparedStatement.setNull(i + 1, (Integer)objectArray2[1], (String)objectArray2[2]);
                        continue;
                    }
                    if (objectArray2[0] instanceof InputStream) {
                        switch ((Integer)objectArray2[2]) {
                            case 0: {
                                preparedStatement.setUnicodeStream(i + 1, (InputStream)objectArray2[0], (Integer)objectArray2[1]);
                                break;
                            }
                            case 1: {
                                preparedStatement.setBinaryStream(i + 1, (InputStream)objectArray2[0], (Integer)objectArray2[1]);
                                break;
                            }
                            case 2: {
                                preparedStatement.setAsciiStream(i + 1, (InputStream)objectArray2[0], (Integer)objectArray2[1]);
                                break;
                            }
                            default: {
                                throw new SQLException(this.resBundle.handleGetObject("jdbcrowsetimpl.paramtype").toString());
                            }
                        }
                    }
                    if (objectArray2[1] instanceof Integer && objectArray2[2] instanceof Integer) {
                        preparedStatement.setObject(i + 1, objectArray2[0], (Integer)objectArray2[1], (int)((Integer)objectArray2[2]));
                        continue;
                    }
                    throw new SQLException(this.resBundle.handleGetObject("jdbcrowsetimpl.paramtype").toString());
                }
                preparedStatement.setObject(i + 1, objectArray[i]);
                continue;
            }
            preparedStatement.setObject(i + 1, objectArray[i]);
        }
    }

    @Override
    public boolean next() throws SQLException {
        this.checkState();
        boolean bl = this.rs.next();
        this.notifyCursorMoved();
        return bl;
    }

    @Override
    public void close() throws SQLException {
        if (this.rs != null) {
            this.rs.close();
        }
        if (this.ps != null) {
            this.ps.close();
        }
        if (this.conn != null) {
            this.conn.close();
        }
    }

    @Override
    public boolean wasNull() throws SQLException {
        this.checkState();
        return this.rs.wasNull();
    }

    @Override
    public String getString(int n) throws SQLException {
        this.checkState();
        return this.rs.getString(n);
    }

    @Override
    public boolean getBoolean(int n) throws SQLException {
        this.checkState();
        return this.rs.getBoolean(n);
    }

    @Override
    public byte getByte(int n) throws SQLException {
        this.checkState();
        return this.rs.getByte(n);
    }

    @Override
    public short getShort(int n) throws SQLException {
        this.checkState();
        return this.rs.getShort(n);
    }

    @Override
    public int getInt(int n) throws SQLException {
        this.checkState();
        return this.rs.getInt(n);
    }

    @Override
    public long getLong(int n) throws SQLException {
        this.checkState();
        return this.rs.getLong(n);
    }

    @Override
    public float getFloat(int n) throws SQLException {
        this.checkState();
        return this.rs.getFloat(n);
    }

    @Override
    public double getDouble(int n) throws SQLException {
        this.checkState();
        return this.rs.getDouble(n);
    }

    @Override
    @Deprecated
    public BigDecimal getBigDecimal(int n, int n2) throws SQLException {
        this.checkState();
        return this.rs.getBigDecimal(n, n2);
    }

    @Override
    public byte[] getBytes(int n) throws SQLException {
        this.checkState();
        return this.rs.getBytes(n);
    }

    @Override
    public Date getDate(int n) throws SQLException {
        this.checkState();
        return this.rs.getDate(n);
    }

    @Override
    public Time getTime(int n) throws SQLException {
        this.checkState();
        return this.rs.getTime(n);
    }

    @Override
    public Timestamp getTimestamp(int n) throws SQLException {
        this.checkState();
        return this.rs.getTimestamp(n);
    }

    @Override
    public InputStream getAsciiStream(int n) throws SQLException {
        this.checkState();
        return this.rs.getAsciiStream(n);
    }

    @Override
    @Deprecated
    public InputStream getUnicodeStream(int n) throws SQLException {
        this.checkState();
        return this.rs.getUnicodeStream(n);
    }

    @Override
    public InputStream getBinaryStream(int n) throws SQLException {
        this.checkState();
        return this.rs.getBinaryStream(n);
    }

    @Override
    public String getString(String string) throws SQLException {
        return this.getString(this.findColumn(string));
    }

    @Override
    public boolean getBoolean(String string) throws SQLException {
        return this.getBoolean(this.findColumn(string));
    }

    @Override
    public byte getByte(String string) throws SQLException {
        return this.getByte(this.findColumn(string));
    }

    @Override
    public short getShort(String string) throws SQLException {
        return this.getShort(this.findColumn(string));
    }

    @Override
    public int getInt(String string) throws SQLException {
        return this.getInt(this.findColumn(string));
    }

    @Override
    public long getLong(String string) throws SQLException {
        return this.getLong(this.findColumn(string));
    }

    @Override
    public float getFloat(String string) throws SQLException {
        return this.getFloat(this.findColumn(string));
    }

    @Override
    public double getDouble(String string) throws SQLException {
        return this.getDouble(this.findColumn(string));
    }

    @Override
    @Deprecated
    public BigDecimal getBigDecimal(String string, int n) throws SQLException {
        return this.getBigDecimal(this.findColumn(string), n);
    }

    @Override
    public byte[] getBytes(String string) throws SQLException {
        return this.getBytes(this.findColumn(string));
    }

    @Override
    public Date getDate(String string) throws SQLException {
        return this.getDate(this.findColumn(string));
    }

    @Override
    public Time getTime(String string) throws SQLException {
        return this.getTime(this.findColumn(string));
    }

    @Override
    public Timestamp getTimestamp(String string) throws SQLException {
        return this.getTimestamp(this.findColumn(string));
    }

    @Override
    public InputStream getAsciiStream(String string) throws SQLException {
        return this.getAsciiStream(this.findColumn(string));
    }

    @Override
    @Deprecated
    public InputStream getUnicodeStream(String string) throws SQLException {
        return this.getUnicodeStream(this.findColumn(string));
    }

    @Override
    public InputStream getBinaryStream(String string) throws SQLException {
        return this.getBinaryStream(this.findColumn(string));
    }

    @Override
    public SQLWarning getWarnings() throws SQLException {
        this.checkState();
        return this.rs.getWarnings();
    }

    @Override
    public void clearWarnings() throws SQLException {
        this.checkState();
        this.rs.clearWarnings();
    }

    @Override
    public String getCursorName() throws SQLException {
        this.checkState();
        return this.rs.getCursorName();
    }

    @Override
    public ResultSetMetaData getMetaData() throws SQLException {
        this.checkState();
        try {
            this.checkState();
        }
        catch (SQLException sQLException) {
            this.prepare();
            return this.ps.getMetaData();
        }
        return this.rs.getMetaData();
    }

    @Override
    public Object getObject(int n) throws SQLException {
        this.checkState();
        return this.rs.getObject(n);
    }

    @Override
    public Object getObject(String string) throws SQLException {
        return this.getObject(this.findColumn(string));
    }

    @Override
    public int findColumn(String string) throws SQLException {
        this.checkState();
        return this.rs.findColumn(string);
    }

    @Override
    public Reader getCharacterStream(int n) throws SQLException {
        this.checkState();
        return this.rs.getCharacterStream(n);
    }

    @Override
    public Reader getCharacterStream(String string) throws SQLException {
        return this.getCharacterStream(this.findColumn(string));
    }

    @Override
    public BigDecimal getBigDecimal(int n) throws SQLException {
        this.checkState();
        return this.rs.getBigDecimal(n);
    }

    @Override
    public BigDecimal getBigDecimal(String string) throws SQLException {
        return this.getBigDecimal(this.findColumn(string));
    }

    @Override
    public boolean isBeforeFirst() throws SQLException {
        this.checkState();
        return this.rs.isBeforeFirst();
    }

    @Override
    public boolean isAfterLast() throws SQLException {
        this.checkState();
        return this.rs.isAfterLast();
    }

    @Override
    public boolean isFirst() throws SQLException {
        this.checkState();
        return this.rs.isFirst();
    }

    @Override
    public boolean isLast() throws SQLException {
        this.checkState();
        return this.rs.isLast();
    }

    @Override
    public void beforeFirst() throws SQLException {
        this.checkState();
        this.rs.beforeFirst();
        this.notifyCursorMoved();
    }

    @Override
    public void afterLast() throws SQLException {
        this.checkState();
        this.rs.afterLast();
        this.notifyCursorMoved();
    }

    @Override
    public boolean first() throws SQLException {
        this.checkState();
        boolean bl = this.rs.first();
        this.notifyCursorMoved();
        return bl;
    }

    @Override
    public boolean last() throws SQLException {
        this.checkState();
        boolean bl = this.rs.last();
        this.notifyCursorMoved();
        return bl;
    }

    @Override
    public int getRow() throws SQLException {
        this.checkState();
        return this.rs.getRow();
    }

    @Override
    public boolean absolute(int n) throws SQLException {
        this.checkState();
        boolean bl = this.rs.absolute(n);
        this.notifyCursorMoved();
        return bl;
    }

    @Override
    public boolean relative(int n) throws SQLException {
        this.checkState();
        boolean bl = this.rs.relative(n);
        this.notifyCursorMoved();
        return bl;
    }

    @Override
    public boolean previous() throws SQLException {
        this.checkState();
        boolean bl = this.rs.previous();
        this.notifyCursorMoved();
        return bl;
    }

    @Override
    public void setFetchDirection(int n) throws SQLException {
        this.checkState();
        this.rs.setFetchDirection(n);
    }

    @Override
    public int getFetchDirection() throws SQLException {
        try {
            this.checkState();
        }
        catch (SQLException sQLException) {
            super.getFetchDirection();
        }
        return this.rs.getFetchDirection();
    }

    @Override
    public void setFetchSize(int n) throws SQLException {
        this.checkState();
        this.rs.setFetchSize(n);
    }

    @Override
    public int getType() throws SQLException {
        try {
            this.checkState();
        }
        catch (SQLException sQLException) {
            return super.getType();
        }
        if (this.rs == null) {
            return super.getType();
        }
        int n = this.rs.getType();
        return n;
    }

    @Override
    public int getConcurrency() throws SQLException {
        try {
            this.checkState();
        }
        catch (SQLException sQLException) {
            super.getConcurrency();
        }
        return this.rs.getConcurrency();
    }

    @Override
    public boolean rowUpdated() throws SQLException {
        this.checkState();
        return this.rs.rowUpdated();
    }

    @Override
    public boolean rowInserted() throws SQLException {
        this.checkState();
        return this.rs.rowInserted();
    }

    @Override
    public boolean rowDeleted() throws SQLException {
        this.checkState();
        return this.rs.rowDeleted();
    }

    @Override
    public void updateNull(int n) throws SQLException {
        this.checkState();
        this.checkTypeConcurrency();
        this.rs.updateNull(n);
    }

    @Override
    public void updateBoolean(int n, boolean bl) throws SQLException {
        this.checkState();
        this.checkTypeConcurrency();
        this.rs.updateBoolean(n, bl);
    }

    @Override
    public void updateByte(int n, byte by) throws SQLException {
        this.checkState();
        this.checkTypeConcurrency();
        this.rs.updateByte(n, by);
    }

    @Override
    public void updateShort(int n, short s) throws SQLException {
        this.checkState();
        this.checkTypeConcurrency();
        this.rs.updateShort(n, s);
    }

    @Override
    public void updateInt(int n, int n2) throws SQLException {
        this.checkState();
        this.checkTypeConcurrency();
        this.rs.updateInt(n, n2);
    }

    @Override
    public void updateLong(int n, long l) throws SQLException {
        this.checkState();
        this.checkTypeConcurrency();
        this.rs.updateLong(n, l);
    }

    @Override
    public void updateFloat(int n, float f) throws SQLException {
        this.checkState();
        this.checkTypeConcurrency();
        this.rs.updateFloat(n, f);
    }

    @Override
    public void updateDouble(int n, double d) throws SQLException {
        this.checkState();
        this.checkTypeConcurrency();
        this.rs.updateDouble(n, d);
    }

    @Override
    public void updateBigDecimal(int n, BigDecimal bigDecimal) throws SQLException {
        this.checkState();
        this.checkTypeConcurrency();
        this.rs.updateBigDecimal(n, bigDecimal);
    }

    @Override
    public void updateString(int n, String string) throws SQLException {
        this.checkState();
        this.checkTypeConcurrency();
        this.rs.updateString(n, string);
    }

    @Override
    public void updateBytes(int n, byte[] byArray) throws SQLException {
        this.checkState();
        this.checkTypeConcurrency();
        this.rs.updateBytes(n, byArray);
    }

    @Override
    public void updateDate(int n, Date date) throws SQLException {
        this.checkState();
        this.checkTypeConcurrency();
        this.rs.updateDate(n, date);
    }

    @Override
    public void updateTime(int n, Time time) throws SQLException {
        this.checkState();
        this.checkTypeConcurrency();
        this.rs.updateTime(n, time);
    }

    @Override
    public void updateTimestamp(int n, Timestamp timestamp) throws SQLException {
        this.checkState();
        this.checkTypeConcurrency();
        this.rs.updateTimestamp(n, timestamp);
    }

    @Override
    public void updateAsciiStream(int n, InputStream inputStream, int n2) throws SQLException {
        this.checkState();
        this.checkTypeConcurrency();
        this.rs.updateAsciiStream(n, inputStream, n2);
    }

    @Override
    public void updateBinaryStream(int n, InputStream inputStream, int n2) throws SQLException {
        this.checkState();
        this.checkTypeConcurrency();
        this.rs.updateBinaryStream(n, inputStream, n2);
    }

    @Override
    public void updateCharacterStream(int n, Reader reader, int n2) throws SQLException {
        this.checkState();
        this.checkTypeConcurrency();
        this.rs.updateCharacterStream(n, reader, n2);
    }

    @Override
    public void updateObject(int n, Object object, int n2) throws SQLException {
        this.checkState();
        this.checkTypeConcurrency();
        this.rs.updateObject(n, object, n2);
    }

    @Override
    public void updateObject(int n, Object object) throws SQLException {
        this.checkState();
        this.checkTypeConcurrency();
        this.rs.updateObject(n, object);
    }

    @Override
    public void updateNull(String string) throws SQLException {
        this.updateNull(this.findColumn(string));
    }

    @Override
    public void updateBoolean(String string, boolean bl) throws SQLException {
        this.updateBoolean(this.findColumn(string), bl);
    }

    @Override
    public void updateByte(String string, byte by) throws SQLException {
        this.updateByte(this.findColumn(string), by);
    }

    @Override
    public void updateShort(String string, short s) throws SQLException {
        this.updateShort(this.findColumn(string), s);
    }

    @Override
    public void updateInt(String string, int n) throws SQLException {
        this.updateInt(this.findColumn(string), n);
    }

    @Override
    public void updateLong(String string, long l) throws SQLException {
        this.updateLong(this.findColumn(string), l);
    }

    @Override
    public void updateFloat(String string, float f) throws SQLException {
        this.updateFloat(this.findColumn(string), f);
    }

    @Override
    public void updateDouble(String string, double d) throws SQLException {
        this.updateDouble(this.findColumn(string), d);
    }

    @Override
    public void updateBigDecimal(String string, BigDecimal bigDecimal) throws SQLException {
        this.updateBigDecimal(this.findColumn(string), bigDecimal);
    }

    @Override
    public void updateString(String string, String string2) throws SQLException {
        this.updateString(this.findColumn(string), string2);
    }

    @Override
    public void updateBytes(String string, byte[] byArray) throws SQLException {
        this.updateBytes(this.findColumn(string), byArray);
    }

    @Override
    public void updateDate(String string, Date date) throws SQLException {
        this.updateDate(this.findColumn(string), date);
    }

    @Override
    public void updateTime(String string, Time time) throws SQLException {
        this.updateTime(this.findColumn(string), time);
    }

    @Override
    public void updateTimestamp(String string, Timestamp timestamp) throws SQLException {
        this.updateTimestamp(this.findColumn(string), timestamp);
    }

    @Override
    public void updateAsciiStream(String string, InputStream inputStream, int n) throws SQLException {
        this.updateAsciiStream(this.findColumn(string), inputStream, n);
    }

    @Override
    public void updateBinaryStream(String string, InputStream inputStream, int n) throws SQLException {
        this.updateBinaryStream(this.findColumn(string), inputStream, n);
    }

    @Override
    public void updateCharacterStream(String string, Reader reader, int n) throws SQLException {
        this.updateCharacterStream(this.findColumn(string), reader, n);
    }

    @Override
    public void updateObject(String string, Object object, int n) throws SQLException {
        this.updateObject(this.findColumn(string), object, n);
    }

    @Override
    public void updateObject(String string, Object object) throws SQLException {
        this.updateObject(this.findColumn(string), object);
    }

    @Override
    public void insertRow() throws SQLException {
        this.checkState();
        this.rs.insertRow();
        this.notifyRowChanged();
    }

    @Override
    public void updateRow() throws SQLException {
        this.checkState();
        this.rs.updateRow();
        this.notifyRowChanged();
    }

    @Override
    public void deleteRow() throws SQLException {
        this.checkState();
        this.rs.deleteRow();
        this.notifyRowChanged();
    }

    @Override
    public void refreshRow() throws SQLException {
        this.checkState();
        this.rs.refreshRow();
    }

    @Override
    public void cancelRowUpdates() throws SQLException {
        this.checkState();
        this.rs.cancelRowUpdates();
        this.notifyRowChanged();
    }

    @Override
    public void moveToInsertRow() throws SQLException {
        this.checkState();
        this.rs.moveToInsertRow();
    }

    @Override
    public void moveToCurrentRow() throws SQLException {
        this.checkState();
        this.rs.moveToCurrentRow();
    }

    @Override
    public Statement getStatement() throws SQLException {
        if (this.rs != null) {
            return this.rs.getStatement();
        }
        return null;
    }

    @Override
    public Object getObject(int n, Map<String, Class<?>> map) throws SQLException {
        this.checkState();
        return this.rs.getObject(n, map);
    }

    @Override
    public Ref getRef(int n) throws SQLException {
        this.checkState();
        return this.rs.getRef(n);
    }

    @Override
    public Blob getBlob(int n) throws SQLException {
        this.checkState();
        return this.rs.getBlob(n);
    }

    @Override
    public Clob getClob(int n) throws SQLException {
        this.checkState();
        return this.rs.getClob(n);
    }

    @Override
    public Array getArray(int n) throws SQLException {
        this.checkState();
        return this.rs.getArray(n);
    }

    @Override
    public Object getObject(String string, Map<String, Class<?>> map) throws SQLException {
        return this.getObject(this.findColumn(string), map);
    }

    @Override
    public Ref getRef(String string) throws SQLException {
        return this.getRef(this.findColumn(string));
    }

    @Override
    public Blob getBlob(String string) throws SQLException {
        return this.getBlob(this.findColumn(string));
    }

    @Override
    public Clob getClob(String string) throws SQLException {
        return this.getClob(this.findColumn(string));
    }

    @Override
    public Array getArray(String string) throws SQLException {
        return this.getArray(this.findColumn(string));
    }

    @Override
    public Date getDate(int n, Calendar calendar) throws SQLException {
        this.checkState();
        return this.rs.getDate(n, calendar);
    }

    @Override
    public Date getDate(String string, Calendar calendar) throws SQLException {
        return this.getDate(this.findColumn(string), calendar);
    }

    @Override
    public Time getTime(int n, Calendar calendar) throws SQLException {
        this.checkState();
        return this.rs.getTime(n, calendar);
    }

    @Override
    public Time getTime(String string, Calendar calendar) throws SQLException {
        return this.getTime(this.findColumn(string), calendar);
    }

    @Override
    public Timestamp getTimestamp(int n, Calendar calendar) throws SQLException {
        this.checkState();
        return this.rs.getTimestamp(n, calendar);
    }

    @Override
    public Timestamp getTimestamp(String string, Calendar calendar) throws SQLException {
        return this.getTimestamp(this.findColumn(string), calendar);
    }

    @Override
    public void updateRef(int n, Ref ref) throws SQLException {
        this.checkState();
        this.rs.updateRef(n, ref);
    }

    @Override
    public void updateRef(String string, Ref ref) throws SQLException {
        this.updateRef(this.findColumn(string), ref);
    }

    @Override
    public void updateClob(int n, Clob clob) throws SQLException {
        this.checkState();
        this.rs.updateClob(n, clob);
    }

    @Override
    public void updateClob(String string, Clob clob) throws SQLException {
        this.updateClob(this.findColumn(string), clob);
    }

    @Override
    public void updateBlob(int n, Blob blob) throws SQLException {
        this.checkState();
        this.rs.updateBlob(n, blob);
    }

    @Override
    public void updateBlob(String string, Blob blob) throws SQLException {
        this.updateBlob(this.findColumn(string), blob);
    }

    @Override
    public void updateArray(int n, Array array) throws SQLException {
        this.checkState();
        this.rs.updateArray(n, array);
    }

    @Override
    public void updateArray(String string, Array array) throws SQLException {
        this.updateArray(this.findColumn(string), array);
    }

    @Override
    public URL getURL(int n) throws SQLException {
        this.checkState();
        return this.rs.getURL(n);
    }

    @Override
    public URL getURL(String string) throws SQLException {
        return this.getURL(this.findColumn(string));
    }

    @Override
    public RowSetWarning getRowSetWarnings() throws SQLException {
        return null;
    }

    @Override
    public void unsetMatchColumn(int[] nArray) throws SQLException {
        int n;
        for (n = 0; n < nArray.length; ++n) {
            int n2 = Integer.parseInt(this.iMatchColumns.get(n).toString());
            if (nArray[n] == n2) continue;
            throw new SQLException(this.resBundle.handleGetObject("jdbcrowsetimpl.matchcols").toString());
        }
        for (n = 0; n < nArray.length; ++n) {
            this.iMatchColumns.set(n, -1);
        }
    }

    @Override
    public void unsetMatchColumn(String[] stringArray) throws SQLException {
        int n;
        for (n = 0; n < stringArray.length; ++n) {
            if (stringArray[n].equals(this.strMatchColumns.get(n))) continue;
            throw new SQLException(this.resBundle.handleGetObject("jdbcrowsetimpl.matchcols").toString());
        }
        for (n = 0; n < stringArray.length; ++n) {
            this.strMatchColumns.set(n, null);
        }
    }

    @Override
    public String[] getMatchColumnNames() throws SQLException {
        Object[] objectArray = new String[this.strMatchColumns.size()];
        if (this.strMatchColumns.get(0) == null) {
            throw new SQLException(this.resBundle.handleGetObject("jdbcrowsetimpl.setmatchcols").toString());
        }
        this.strMatchColumns.copyInto(objectArray);
        return objectArray;
    }

    @Override
    public int[] getMatchColumnIndexes() throws SQLException {
        Object[] objectArray = new Integer[this.iMatchColumns.size()];
        int[] nArray = new int[this.iMatchColumns.size()];
        int n = this.iMatchColumns.get(0);
        if (n == -1) {
            throw new SQLException(this.resBundle.handleGetObject("jdbcrowsetimpl.setmatchcols").toString());
        }
        this.iMatchColumns.copyInto(objectArray);
        for (int i = 0; i < objectArray.length; ++i) {
            nArray[i] = (Integer)objectArray[i];
        }
        return nArray;
    }

    @Override
    public void setMatchColumn(int[] nArray) throws SQLException {
        int n;
        for (n = 0; n < nArray.length; ++n) {
            if (nArray[n] >= 0) continue;
            throw new SQLException(this.resBundle.handleGetObject("jdbcrowsetimpl.matchcols1").toString());
        }
        for (n = 0; n < nArray.length; ++n) {
            this.iMatchColumns.add(n, nArray[n]);
        }
    }

    @Override
    public void setMatchColumn(String[] stringArray) throws SQLException {
        int n;
        for (n = 0; n < stringArray.length; ++n) {
            if (stringArray[n] != null && !stringArray[n].equals("")) continue;
            throw new SQLException(this.resBundle.handleGetObject("jdbcrowsetimpl.matchcols2").toString());
        }
        for (n = 0; n < stringArray.length; ++n) {
            this.strMatchColumns.add(n, stringArray[n]);
        }
    }

    @Override
    public void setMatchColumn(int n) throws SQLException {
        if (n < 0) {
            throw new SQLException(this.resBundle.handleGetObject("jdbcrowsetimpl.matchcols1").toString());
        }
        this.iMatchColumns.set(0, n);
    }

    @Override
    public void setMatchColumn(String string) throws SQLException {
        if (string == null || (string = string.trim()).equals("")) {
            throw new SQLException(this.resBundle.handleGetObject("jdbcrowsetimpl.matchcols2").toString());
        }
        this.strMatchColumns.set(0, string);
    }

    @Override
    public void unsetMatchColumn(int n) throws SQLException {
        if (!this.iMatchColumns.get(0).equals(n)) {
            throw new SQLException(this.resBundle.handleGetObject("jdbcrowsetimpl.unsetmatch").toString());
        }
        if (this.strMatchColumns.get(0) != null) {
            throw new SQLException(this.resBundle.handleGetObject("jdbcrowsetimpl.usecolname").toString());
        }
        this.iMatchColumns.set(0, -1);
    }

    @Override
    public void unsetMatchColumn(String string) throws SQLException {
        string = string.trim();
        if (!this.strMatchColumns.get(0).equals(string)) {
            throw new SQLException(this.resBundle.handleGetObject("jdbcrowsetimpl.unsetmatch").toString());
        }
        if (this.iMatchColumns.get(0) > 0) {
            throw new SQLException(this.resBundle.handleGetObject("jdbcrowsetimpl.usecolid").toString());
        }
        this.strMatchColumns.set(0, null);
    }

    public DatabaseMetaData getDatabaseMetaData() throws SQLException {
        Connection connection = this.connect();
        return connection.getMetaData();
    }

    public ParameterMetaData getParameterMetaData() throws SQLException {
        this.prepare();
        return this.ps.getParameterMetaData();
    }

    @Override
    public void commit() throws SQLException {
        this.conn.commit();
        if (this.conn.getHoldability() != 1) {
            this.rs = null;
        }
    }

    @Override
    public void setAutoCommit(boolean bl) throws SQLException {
        if (this.conn != null) {
            this.conn.setAutoCommit(bl);
        } else {
            this.conn = this.connect();
            this.conn.setAutoCommit(bl);
        }
    }

    @Override
    public boolean getAutoCommit() throws SQLException {
        return this.conn.getAutoCommit();
    }

    @Override
    public void rollback() throws SQLException {
        this.conn.rollback();
        this.rs = null;
    }

    @Override
    public void rollback(Savepoint savepoint) throws SQLException {
        this.conn.rollback(savepoint);
    }

    protected void setParams() throws SQLException {
        if (this.rs == null) {
            this.setType(1004);
            this.setConcurrency(1008);
        } else {
            this.setType(this.rs.getType());
            this.setConcurrency(this.rs.getConcurrency());
        }
    }

    private void checkTypeConcurrency() throws SQLException {
        if (this.rs.getType() == 1003 || this.rs.getConcurrency() == 1007) {
            throw new SQLException(this.resBundle.handleGetObject("jdbcrowsetimpl.resnotupd").toString());
        }
    }

    protected Connection getConnection() {
        return this.conn;
    }

    protected void setConnection(Connection connection) {
        this.conn = connection;
    }

    protected PreparedStatement getPreparedStatement() {
        return this.ps;
    }

    protected void setPreparedStatement(PreparedStatement preparedStatement) {
        this.ps = preparedStatement;
    }

    protected ResultSet getResultSet() throws SQLException {
        this.checkState();
        return this.rs;
    }

    protected void setResultSet(ResultSet resultSet) {
        this.rs = resultSet;
    }

    @Override
    public void setCommand(String string) throws SQLException {
        if (this.getCommand() != null) {
            if (!this.getCommand().equals(string)) {
                super.setCommand(string);
                this.ps = null;
                this.rs = null;
            }
        } else {
            super.setCommand(string);
        }
    }

    @Override
    public void setDataSourceName(String string) throws SQLException {
        if (this.getDataSourceName() != null) {
            if (!this.getDataSourceName().equals(string)) {
                super.setDataSourceName(string);
                this.conn = null;
                this.ps = null;
                this.rs = null;
            }
        } else {
            super.setDataSourceName(string);
        }
    }

    @Override
    public void setUrl(String string) throws SQLException {
        if (this.getUrl() != null) {
            if (!this.getUrl().equals(string)) {
                super.setUrl(string);
                this.conn = null;
                this.ps = null;
                this.rs = null;
            }
        } else {
            super.setUrl(string);
        }
    }

    @Override
    public void setUsername(String string) {
        if (this.getUsername() != null) {
            if (!this.getUsername().equals(string)) {
                super.setUsername(string);
                this.conn = null;
                this.ps = null;
                this.rs = null;
            }
        } else {
            super.setUsername(string);
        }
    }

    @Override
    public void setPassword(String string) {
        if (this.getPassword() != null) {
            if (!this.getPassword().equals(string)) {
                super.setPassword(string);
                this.conn = null;
                this.ps = null;
                this.rs = null;
            }
        } else {
            super.setPassword(string);
        }
    }

    @Override
    public void setType(int n) throws SQLException {
        int n2;
        try {
            n2 = this.getType();
        }
        catch (SQLException sQLException) {
            n2 = 0;
        }
        if (n2 != n) {
            super.setType(n);
        }
    }

    @Override
    public void setConcurrency(int n) throws SQLException {
        int n2;
        try {
            n2 = this.getConcurrency();
        }
        catch (NullPointerException nullPointerException) {
            n2 = 0;
        }
        if (n2 != n) {
            super.setConcurrency(n);
        }
    }

    @Override
    public SQLXML getSQLXML(int n) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public SQLXML getSQLXML(String string) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public RowId getRowId(int n) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public RowId getRowId(String string) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateRowId(int n, RowId rowId) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateRowId(String string, RowId rowId) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public int getHoldability() throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public boolean isClosed() throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateNString(int n, String string) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateNString(String string, String string2) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateNClob(int n, NClob nClob) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateNClob(String string, NClob nClob) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public NClob getNClob(int n) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public NClob getNClob(String string) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public <T> T unwrap(Class<T> clazz) throws SQLException {
        return null;
    }

    @Override
    public boolean isWrapperFor(Class<?> clazz) throws SQLException {
        return false;
    }

    @Override
    public void setSQLXML(int n, SQLXML sQLXML) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setSQLXML(String string, SQLXML sQLXML) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setRowId(int n, RowId rowId) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setRowId(String string, RowId rowId) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setNString(int n, String string) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setNCharacterStream(int n, Reader reader) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setNClob(String string, NClob nClob) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public Reader getNCharacterStream(int n) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public Reader getNCharacterStream(String string) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateSQLXML(int n, SQLXML sQLXML) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateSQLXML(String string, SQLXML sQLXML) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public String getNString(int n) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public String getNString(String string) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateNCharacterStream(int n, Reader reader, long l) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateNCharacterStream(String string, Reader reader, long l) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateNCharacterStream(int n, Reader reader) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateNCharacterStream(String string, Reader reader) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateBlob(int n, InputStream inputStream, long l) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateBlob(String string, InputStream inputStream, long l) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateBlob(int n, InputStream inputStream) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateBlob(String string, InputStream inputStream) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateClob(int n, Reader reader, long l) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateClob(String string, Reader reader, long l) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateClob(int n, Reader reader) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateClob(String string, Reader reader) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateNClob(int n, Reader reader, long l) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateNClob(String string, Reader reader, long l) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateNClob(int n, Reader reader) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateNClob(String string, Reader reader) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateAsciiStream(int n, InputStream inputStream, long l) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateBinaryStream(int n, InputStream inputStream, long l) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateCharacterStream(int n, Reader reader, long l) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateAsciiStream(String string, InputStream inputStream, long l) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateAsciiStream(int n, InputStream inputStream) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateAsciiStream(String string, InputStream inputStream) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateBinaryStream(String string, InputStream inputStream, long l) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateBinaryStream(int n, InputStream inputStream) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateBinaryStream(String string, InputStream inputStream) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateCharacterStream(String string, Reader reader, long l) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateCharacterStream(int n, Reader reader) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void updateCharacterStream(String string, Reader reader) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setURL(int n, URL uRL) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setNClob(int n, Reader reader) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setNClob(String string, Reader reader, long l) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setNClob(String string, Reader reader) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setNClob(int n, Reader reader, long l) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setNClob(int n, NClob nClob) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setNString(String string, String string2) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setNCharacterStream(int n, Reader reader, long l) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setNCharacterStream(String string, Reader reader, long l) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setNCharacterStream(String string, Reader reader) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setTimestamp(String string, Timestamp timestamp, Calendar calendar) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setClob(String string, Reader reader, long l) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setClob(String string, Clob clob) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setClob(String string, Reader reader) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setDate(String string, Date date) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setDate(String string, Date date, Calendar calendar) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setTime(String string, Time time) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setTime(String string, Time time, Calendar calendar) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setClob(int n, Reader reader) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setClob(int n, Reader reader, long l) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setBlob(int n, InputStream inputStream, long l) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setBlob(int n, InputStream inputStream) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setBlob(String string, InputStream inputStream, long l) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setBlob(String string, Blob blob) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setBlob(String string, InputStream inputStream) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setObject(String string, Object object, int n, int n2) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setObject(String string, Object object, int n) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setObject(String string, Object object) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setAsciiStream(String string, InputStream inputStream, int n) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setBinaryStream(String string, InputStream inputStream, int n) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setCharacterStream(String string, Reader reader, int n) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setAsciiStream(String string, InputStream inputStream) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setBinaryStream(String string, InputStream inputStream) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setCharacterStream(String string, Reader reader) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setBigDecimal(String string, BigDecimal bigDecimal) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setString(String string, String string2) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setBytes(String string, byte[] byArray) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setTimestamp(String string, Timestamp timestamp) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setNull(String string, int n) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setNull(String string, int n, String string2) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setBoolean(String string, boolean bl) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setByte(String string, byte by) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setShort(String string, short s) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setInt(String string, int n) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setLong(String string, long l) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setFloat(String string, float f) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    @Override
    public void setDouble(String string, double d) throws SQLException {
        throw new SQLFeatureNotSupportedException(this.resBundle.handleGetObject("jdbcrowsetimpl.featnotsupp").toString());
    }

    private void readObject(ObjectInputStream objectInputStream) throws IOException, ClassNotFoundException {
        objectInputStream.defaultReadObject();
        try {
            this.resBundle = JdbcRowSetResourceBundle.getJdbcRowSetResourceBundle();
        }
        catch (IOException iOException) {
            // empty catch block
        }
    }

    @Override
    public <T> T getObject(int n, Class<T> clazz) throws SQLException {
        throw new SQLFeatureNotSupportedException("Not supported yet.");
    }

    @Override
    public <T> T getObject(String string, Class<T> clazz) throws SQLException {
        throw new SQLFeatureNotSupportedException("Not supported yet.");
    }
}
