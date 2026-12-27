package tachiyomi.data

import app.cash.sqldelight.Query
import app.cash.sqldelight.Transacter
import app.cash.sqldelight.db.QueryResult
import app.cash.sqldelight.db.SqlCursor
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.db.SqlPreparedStatement
import app.cash.sqldelight.db.SqlSchema
import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.sql.PreparedStatement
import java.sql.ResultSet
import java.sql.Types
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArraySet

/**
 * Pure-JVM [SqlDriver] backed by `org.xerial:sqlite-jdbc` so Android's real SQLDelight
 * `Database` (`tachiyomi.db`) and `AnimeDatabase` (`tachiyomi.animedb`) execute natively on desktop.
 */
class DesktopJdbcSqlDriver(
    val dbFile: File,
    schema: SqlSchema<QueryResult.Value<Unit>>,
) : SqlDriver {

    private val lock = Any()
    private val connection: Connection
    private val listeners = ConcurrentHashMap<String, CopyOnWriteArraySet<Query.Listener>>()
    private val transactionLocal = ThreadLocal<Transacter.Transaction?>()

    init {
        dbFile.parentFile?.mkdirs()
        connection = DriverManager.getConnection("jdbc:sqlite:${dbFile.absolutePath}")
        synchronized(lock) {
            connection.createStatement().use { stmt ->
                stmt.execute("PRAGMA journal_mode=WAL")
                stmt.execute("PRAGMA foreign_keys=ON")
                stmt.execute("PRAGMA busy_timeout=5000")
            }
            val currentVersion = connection.createStatement().use { stmt ->
                stmt.executeQuery("PRAGMA user_version").use { rs ->
                    if (rs.next()) rs.getLong(1) else 0L
                }
            }
            if (currentVersion == 0L) {
                schema.create(this)
                setUserVersion(schema.version)
            } else if (currentVersion < schema.version) {
                schema.migrate(this, currentVersion, schema.version)
                setUserVersion(schema.version)
            }
        }
    }

    private fun setUserVersion(version: Long) {
        connection.createStatement().use { stmt ->
            stmt.execute("PRAGMA user_version = $version")
        }
    }

    override fun <R> executeQuery(
        identifier: Int?,
        sql: String,
        mapper: (SqlCursor) -> QueryResult<R>,
        parameters: Int,
        binders: (SqlPreparedStatement.() -> Unit)?,
    ): QueryResult<R> = synchronized(lock) {
        connection.prepareStatement(sql).use { ps ->
            if (binders != null) {
                JdbcPreparedStatement(ps).binders()
            }
            ps.executeQuery().use { rs ->
                mapper(JdbcCursor(rs))
            }
        }
    }

    override fun execute(
        identifier: Int?,
        sql: String,
        parameters: Int,
        binders: (SqlPreparedStatement.() -> Unit)?,
    ): QueryResult<Long> = synchronized(lock) {
        connection.prepareStatement(sql).use { ps ->
            if (binders != null) {
                JdbcPreparedStatement(ps).binders()
            }
            val isResult = ps.execute()
            val updated = if (isResult) 0L else ps.updateCount.toLong().coerceAtLeast(0L)
            QueryResult.Value(updated)
        }
    }

    override fun newTransaction(): QueryResult<Transacter.Transaction> {
        val enclosing = transactionLocal.get()
        val tx = Transaction(enclosing)
        transactionLocal.set(tx)
        if (enclosing == null) {
            synchronized(lock) {
                connection.createStatement().use { it.execute("BEGIN IMMEDIATE") }
            }
        }
        return QueryResult.Value(tx)
    }

    override fun currentTransaction(): Transacter.Transaction? = transactionLocal.get()

    override fun addListener(vararg queryKeys: String, listener: Query.Listener) {
        queryKeys.forEach { key ->
            listeners.computeIfAbsent(key) { CopyOnWriteArraySet() }.add(listener)
        }
    }

    override fun removeListener(vararg queryKeys: String, listener: Query.Listener) {
        queryKeys.forEach { key ->
            listeners[key]?.remove(listener)
        }
    }

    override fun notifyListeners(vararg queryKeys: String) {
        val unique = LinkedHashSet<Query.Listener>()
        queryKeys.forEach { key -> listeners[key]?.let(unique::addAll) }
        unique.forEach { it.queryResultsChanged() }
    }

    override fun close() {
        synchronized(lock) {
            runCatching { connection.close() }
        }
    }

    private inner class Transaction(
        override val enclosingTransaction: Transacter.Transaction?,
    ) : Transacter.Transaction() {
        override fun endTransaction(successful: Boolean): QueryResult<Unit> {
            if (enclosingTransaction == null) {
                synchronized(lock) {
                    val sql = if (successful) "COMMIT" else "ROLLBACK"
                    connection.createStatement().use { it.execute(sql) }
                }
            }
            transactionLocal.set(enclosingTransaction)
            return QueryResult.Unit
        }
    }

    private class JdbcPreparedStatement(private val ps: PreparedStatement) : SqlPreparedStatement {
        override fun bindBytes(index: Int, bytes: ByteArray?) {
            val jdbcIdx = index + 1
            if (bytes == null) ps.setNull(jdbcIdx, Types.BLOB) else ps.setBytes(jdbcIdx, bytes)
        }

        override fun bindLong(index: Int, long: Long?) {
            val jdbcIdx = index + 1
            if (long == null) ps.setNull(jdbcIdx, Types.INTEGER) else ps.setLong(jdbcIdx, long)
        }

        override fun bindDouble(index: Int, double: Double?) {
            val jdbcIdx = index + 1
            if (double == null) ps.setNull(jdbcIdx, Types.REAL) else ps.setDouble(jdbcIdx, double)
        }

        override fun bindString(index: Int, string: String?) {
            val jdbcIdx = index + 1
            if (string == null) ps.setNull(jdbcIdx, Types.VARCHAR) else ps.setString(jdbcIdx, string)
        }

        override fun bindBoolean(index: Int, boolean: Boolean?) {
            val jdbcIdx = index + 1
            if (boolean == null) ps.setNull(jdbcIdx, Types.INTEGER) else ps.setLong(jdbcIdx, if (boolean) 1L else 0L)
        }
    }

    private class JdbcCursor(private val rs: ResultSet) : SqlCursor {
        override fun next(): QueryResult<Boolean> = QueryResult.Value(rs.next())

        override fun getString(index: Int): String? = rs.getString(index + 1)

        override fun getLong(index: Int): Long? {
            val v = rs.getLong(index + 1)
            return if (rs.wasNull()) null else v
        }

        override fun getBytes(index: Int): ByteArray? = rs.getBytes(index + 1)

        override fun getDouble(index: Int): Double? {
            val v = rs.getDouble(index + 1)
            return if (rs.wasNull()) null else v
        }

        override fun getBoolean(index: Int): Boolean? {
            val v = rs.getLong(index + 1)
            return if (rs.wasNull()) null else v != 0L
        }
    }
}
