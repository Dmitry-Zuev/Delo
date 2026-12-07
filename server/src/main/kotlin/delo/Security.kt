package delo

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

private val random = SecureRandom()
fun randomKey(n: Int = 32): String = Base64.getUrlEncoder().withoutPadding()
    .encodeToString(ByteArray(n).also { random.nextBytes(it) })
fun digest(token: String): ByteArray =
    MessageDigest.getInstance("SHA-256").digest(token.toByteArray())
fun passwordHash(password: String, salt: String): ByteArray {
    val spec = PBEKeySpec(password.toCharArray(), salt.toByteArray(), 600000, 256)
    return try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded }
    finally { spec.clearPassword() }
}
fun Credentials.normalized(): Credentials {
    val address = email.trim().lowercase()
    checkInput(address.length <= 254 && Regex("""[^@\s]+@[^@\s]+\.[^@\s]+""").matches(address),
        "Проверьте адрес электронной почты")
    checkInput(password.length in 8..128 && password.isNotBlank(), "Пароль должен содержать от 8 до 128 символов")
    return copy(email = address)
}
