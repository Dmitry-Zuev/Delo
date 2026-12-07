package delo

import io.ktor.http.*
import io.ktor.serialization.gson.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun ApplicationCall.key(): String {
    val value = request.headers[HttpHeaders.Authorization].orEmpty()
    if (!value.startsWith("Bearer ")) throw Problem(401, "Требуется авторизация")
    return value.removePrefix("Bearer ")
}
private fun ApplicationCall.id() = parameters["id"]?.toLongOrNull()
    ?: throw Problem(400, "Неверный номер сделки")
private suspend fun <T> io(block: () -> T) = withContext(Dispatchers.IO) { block() }
private suspend inline fun <reified T: Any> ApplicationCall.body(): T {
    val value = receive<T>()
    if (T::class.java.declaredFields.any { field ->
        field.trySetAccessible() && field.get(value) == null
    }) throw Problem(400,"Поле не может быть пустым")
    return value
}
fun Application.api(store: Store) {
    install(ContentNegotiation) { gson() }
    install(StatusPages) {
        exception<Problem> { c, e -> c.respond(HttpStatusCode.fromValue(e.status), mapOf("error" to e.message)) }
        exception<BadRequestException> { c, _ ->
            c.respond(HttpStatusCode.BadRequest, mapOf("error" to "Проверьте поля запроса"))
        }
        exception<Exception> { c, e ->
            c.application.log.error("Сбой обработки запроса", e)
            c.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Ошибка сервера"))
        }
    }
    routing {
        get("/health") { call.respond(mapOf("status" to "ok")) }
        route("/api") {
            post("/register") {
                val data = call.body<Credentials>()
                call.respond(HttpStatusCode.Created, io { store.auth(data,true) })
            }
            post("/login") {
                val data = call.body<Credentials>()
                call.respond(io { store.auth(data,false) })
            }
            post("/logout") {
                val token = call.key()
                io { store.logout(token) }
                call.respond(HttpStatusCode.NoContent)
            }
            get("/deals") {
                val q = call.request.queryParameters["q"].orEmpty()
                call.respond(io { store.search(store.owner(call.key()),q) })
            }
            post("/deals") {
                val data = call.body<Deal>()
                call.respond(HttpStatusCode.Created, io { store.save(store.owner(call.key()), null, data) })
            }
            put("/deals/{id}") {
                val data = call.body<Deal>()
                call.respond(io { store.save(store.owner(call.key()), call.id(), data) })
            }
            delete("/deals/{id}") {
                io { store.remove(store.owner(call.key()), call.id()) }
                call.respond(HttpStatusCode.NoContent)
            }
            get("/chat") { call.respond(io { store.history(store.owner(call.key())) }) }
            post("/chat") {
                val q = call.body<Question>()
                call.respond(io { store.ask(store.owner(call.key()), q.text) })
            }
        }
    }
}
fun main() {
    val store = Store()
    val engine = embeddedServer(Netty, port = System.getenv("PORT")?.toInt() ?: 8080,
        host = System.getenv("HOST") ?: "127.0.0.1") { api(store) }
    Runtime.getRuntime().addShutdownHook(Thread {
        engine.stop(500, 3000)
        store.close()
    })
    engine.start(wait = true)
}
