package muajam.backend.db

import scalasql.*, PostgresDialect.*

case class User[T[_]](
    id: T[Int],
    name: T[String],
    email: T[String],
    tfa_code: T[Option[String]],
    tfa_code_expires_at: T[Option[java.time.LocalDateTime]],
    created_at: T[java.time.LocalDateTime]
)
object User extends Table[User] {
  override def escape: Boolean = true
}
