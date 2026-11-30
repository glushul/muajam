package muajam.backend.util

import at.favre.lib.crypto.bcrypt.BCrypt
import java.security.SecureRandom

object TFACode {
  private val COST = 12

  def hash(code: String): String =
    BCrypt.withDefaults().hashToString(COST, code.toCharArray)

  def verify(code: String, hashed: String): Boolean =
    BCrypt.verifyer().verify(code.toCharArray, hashed).verified

  private val random = new SecureRandom()

  def generate(): String = {
    f"${random.nextInt(10000)}%04d"
  }
}
