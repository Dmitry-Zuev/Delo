package ru.delo.data

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import okhttp3.OkHttpClient

import ru.delo.domain.*

data class Login(val email: String, val password: String)
data class Question(val text: String)
interface Api {
    @POST("api/register") suspend fun register(@Body data: Login): Account
    @POST("api/login") suspend fun login(@Body data: Login): Account
    @POST("api/logout") suspend fun logout()
    @GET("api/deals") suspend fun deals(@Query("q") q: String): List<Deal>
    @POST("api/deals") suspend fun create(@Body deal: Deal): Deal
    @PUT("api/deals/{id}") suspend fun edit(@Path("id") id: Long, @Body deal: Deal): Deal
    @DELETE("api/deals/{id}") suspend fun delete(@Path("id") id: Long)
    @GET("api/chat") suspend fun history(): List<Turn>
    @POST("api/chat") suspend fun ask(@Body request: Question): Turn
}
class Remote(url: String = "http://10.0.2.2:8080/") : Repository {
    @Volatile private var token = ""
    private val client = OkHttpClient.Builder().addInterceptor { chain ->
        val req = chain.request().newBuilder()
        val key = token
        if (key.isNotBlank()) req.header("Authorization","Bearer $key")
        chain.proceed(req.build())
    }.build()
    private val api = Retrofit.Builder().baseUrl(url).client(client)
        .addConverterFactory(GsonConverterFactory.create()).build().create(Api::class.java)
    override suspend fun login(email: String, password: String, register: Boolean): Account {
        val data = Login(email.trim(),password)
        return (if (register) api.register(data) else api.login(data)).also { token = it.token }
    }
    override suspend fun logout() { try { api.logout() } finally { token = "" } }
    override suspend fun deals(query: String) = api.deals(query)
    override suspend fun save(d: Deal) = if (d.id == 0L) api.create(d) else api.edit(d.id,d)
    override suspend fun remove(id: Long) = api.delete(id)
    override suspend fun chat() = api.history()
    override suspend fun ask(text: String) = api.ask(Question(text))
}

