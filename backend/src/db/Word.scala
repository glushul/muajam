package muajam.backend.db

import scalasql.*, PostgresDialect.*

case class Word[T[_]](
    id: T[Int],
    arabic: T[String],
    russian: T[String],
    plural: T[Option[String]],
    module_id: T[Int],
    created_at: T[java.time.LocalDateTime]
)
object Word extends Table[Word]
