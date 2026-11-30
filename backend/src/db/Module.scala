package muajam.backend.db

import scalasql.*, PostgresDialect.*

case class Module[T[_]](
    id: T[Int],
    name: T[String],
    user_id: T[Int],
    created_at: T[java.time.LocalDateTime]
)
object Module extends Table[Module]
