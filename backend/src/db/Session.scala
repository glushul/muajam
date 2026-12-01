package muajam.backend.db

import scalasql.*, PostgresDialect.*

case class Session[T[_]](
    token_hash: T[String],
    user_id: T[Int],
    created_at: T[java.time.LocalDateTime],
    expires_at: T[java.time.LocalDateTime],
    user_agent: T[Option[String]]
)
object Session extends Table[Session]
