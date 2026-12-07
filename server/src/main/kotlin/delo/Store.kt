package delo

import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import java.security.MessageDigest
import java.sql.Connection
import java.sql.ResultSet
import java.time.LocalDate

private fun Connection.update(sql: String, vararg args: Any) =
    prepareStatement(sql).use { st ->
        args.forEachIndexed { i, a -> st.setObject(i + 1, a) }
        st.executeUpdate()
    }
private fun <T> Connection.rows(sql: String, vararg args: Any, map: (ResultSet) -> T) =
    prepareStatement(sql).use { st ->
        args.forEachIndexed { i, a -> st.setObject(i + 1, a) }
        st.executeQuery().use { rs -> buildList { while (rs.next()) add(map(rs)) } }
    }
private fun deal(r: ResultSet) = Deal(r.getLong("id"), r.getString("name"),
    r.getLong("amount"), r.getDate("due").toLocalDate().toString(),
    r.getString("stage"), r.getString("note"))

class Store : AutoCloseable {
    private val pool = HikariDataSource(HikariConfig().apply {
        jdbcUrl = System.getenv("DB_URL") ?: "jdbc:postgresql://localhost:5432/delo"
        username = System.getenv("DB_USER") ?: "delo"
        password = System.getenv("DB_PASSWORD") ?: error("Задайте DB_PASSWORD")
        maximumPoolSize = 8
    })
    init {
        val sql = javaClass.getResource("/schema.sql")!!.readText()
        pool.connection.use { it.createStatement().use { st -> st.execute(sql) } }
    }
    override fun close() = pool.close()
    private fun <T> transaction(block: Connection.() -> T): T = pool.connection.use { c ->
        c.autoCommit = false
        try { c.block().also { c.commit() } }
        catch (e: Exception) { c.rollback(); throw e }
    }
    fun auth(input: Credentials, register: Boolean): Session {
        val (email, password) = input.normalized()
        val salt = randomKey(16)
        val owner = if (register) {
            val hash = passwordHash(password, salt)
            transaction {
                rows("""INSERT INTO accounts(email,salt,password_hash) VALUES(?,?,?)
                    ON CONFLICT(email) DO NOTHING RETURNING id""", email, salt, hash) {
                    it.getLong(1)
                }.firstOrNull() ?: throw Problem(409, "Этот адрес уже зарегистрирован")
            }
        } else {
            val a = transaction {
                rows("SELECT id,salt,password_hash FROM accounts WHERE email=?", email) {
                    Triple(it.getLong(1),it.getString(2),it.getBytes(3))
                }.firstOrNull()
            }
            val hash = passwordHash(password, a?.second ?: salt)
            if (a == null || !MessageDigest.isEqual(hash, a.third))
                throw Problem(401, "Неверная почта или пароль")
            a.first
        }
        val key = randomKey()
        transaction {
            update("DELETE FROM sessions WHERE expires <= now()")
            update("INSERT INTO sessions(token_hash,owner) VALUES(?,?)", digest(key), owner)
        }
        return Session(key,email)
    }
    fun owner(key: String) = transaction {
        rows("SELECT owner FROM sessions WHERE token_hash=? AND expires>now()",digest(key)) {
            it.getLong(1)
        }.firstOrNull() ?: throw Problem(401, "Войдите в аккаунт повторно")
    }
    fun logout(key: String) = transaction {
        update("DELETE FROM sessions WHERE token_hash=?",digest(key))
    }
    private fun Connection.all(uid: Long) =
        rows("SELECT * FROM deals WHERE owner=? ORDER BY due,id", uid, map = ::deal)
    fun search(uid: Long, q: String): List<Deal> {
        checkInput(q.length <= 120, "Запрос длиннее 120 символов")
        val key = q.trim().lowercase().replace('ё','е')
        return transaction { all(uid) }.filter {
            (it.name + " " + it.note).lowercase().replace('ё','е').contains(key)
        }
    }
    fun save(uid: Long, id: Long?, input: Deal): Deal = transaction {
        val d = input.valid()
        val args = arrayOf(d.name, d.amount, LocalDate.parse(d.due), d.stage, d.note, uid)
        if (id == null) rows("""INSERT INTO deals(name,amount,due,stage,note,owner)
            VALUES(?,?,?,?,?,?) RETURNING *""", *args, map = ::deal).single()
        else rows("""UPDATE deals SET name=?,amount=?,due=?,stage=?,note=?
            WHERE owner=? AND id=? RETURNING *""", *args, id, map = ::deal)
            .singleOrNull() ?: throw Problem(404,"Сделка не найдена")
    }
    fun remove(uid: Long, id: Long) = transaction {
        if (update("DELETE FROM deals WHERE owner=? AND id=?",uid,id) == 0)
            throw Problem(404,"Сделка не найдена")
    }
    fun history(uid: Long) = transaction {
        rows("SELECT question,answer FROM turns WHERE owner=? ORDER BY id DESC LIMIT 50",uid) {
            Turn(it.getString(1), it.getString(2))
        }.reversed()
    }
    fun ask(uid: Long, raw: String): Turn = transaction {
        val q = raw.trim()
        checkInput(q.length in 1..300, "Введите от 1 до 300 символов")
        val result = answer(q, all(uid))
        update("INSERT INTO turns(owner,question,answer) VALUES(?,?,?)",uid,q,result)
        Turn(q,result)
    }
}
