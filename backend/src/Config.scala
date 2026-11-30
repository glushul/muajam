package muajam.backend

import zio.*

final case class DbConfig(
    host: String,
    port: Int,
    name: String,
    user: String,
    password: String
) {
  def jdbcUrl: String = s"jdbc:postgresql://$host:$port/$name"
}

final case class AppConfig(
    httpPort: Int,
    db: DbConfig,
    mail: MailConfig
)

final case class MailConfig(
    host: String,
    port: Int,
    user: String,
    password: String,
    from: String,
    fromName: String,
    starttls: Boolean,
    ssl: Boolean
)

private def value(key: String, default: String): String =
  sys.env.getOrElse(key, default)

private def intValue(key: String, default: Int): Int =
  sys.env.get(key).flatMap(_.toIntOption).getOrElse(default)

private def boolValue(key: String, default: Boolean): Boolean =
  sys.env
    .get(key)
    .map(_.trim.toLowerCase)
    .collect {
      case "1" | "true" | "yes" | "on"  => true
      case "0" | "false" | "no" | "off" => false
    }
    .getOrElse(default)

object MailConfig {
  def fromEnv: MailConfig = {
    MailConfig(
      host = value("SMTP_HOST", ""),
      port = intValue("SMTP_PORT", 587),
      user = value("SMTP_USER", ""),
      password = value("SMTP_PASSWORD", ""),
      from = value("SMTP_FROM", ""),
      fromName = value("SMTP_FROM_NAME", "Муаджам"),
      starttls = boolValue("SMTP_STARTTLS", true),
      ssl = boolValue("SMTP_SSL", false)
    )
  }
}

object AppConfig {
  def load: Task[AppConfig] = ZIO.attempt {
    AppConfig(
      httpPort = intValue("HTTP_PORT", 8080),
      db = DbConfig(
        host = value("DB_HOST", "127.0.0.1"),
        port = intValue("DB_PORT", 5432),
        name = value("DB_NAME", "muajam"),
        user = value("DB_USER", "postgres"),
        password = value("DB_PASSWORD", "postgres")
      ),
      mail = MailConfig.fromEnv
    )
  }
}
