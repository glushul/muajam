package muajam.backend

object Config {
  private def value(key: String, default: String): String =
    sys.env.get(key).map(_.trim).filter(_.nonEmpty).getOrElse(default)

  private def intValue(key: String, default: Int): Int =
    sys.env.get(key).flatMap(_.trim.toIntOption).getOrElse(default)

  private def boolValue(key: String, default: Boolean): Boolean =
    sys.env
      .get(key)
      .map(_.trim.toLowerCase)
      .collect {
        case "1" | "true" | "yes" | "on"  => true
        case "0" | "false" | "no" | "off" => false
      }
      .getOrElse(default)

  val httpPort: Int = intValue("HTTP_PORT", 8080)

  object Db {
    val host: String = value("DB_HOST", "127.0.0.1")
    val port: Int = intValue("DB_PORT", 5432)
    val name: String = value("DB_NAME", "muajam")
    val user: String = value("DB_USER", "postgres")
    val password: String = value("DB_PASSWORD", "postgres")

    def jdbcUrl: String = s"jdbc:postgresql://$host:$port/$name"
  }

  object Mail {
    val host: String = value("SMTP_HOST", "")
    val port: Int = intValue("SMTP_PORT", 587)
    val user: String = value("SMTP_USER", "")
    val password: String = value("SMTP_PASSWORD", "")
    val from: String = value("SMTP_FROM", "")
    val fromName: String = value("SMTP_FROM_NAME", "Муаджам")
    val starttls: Boolean = boolValue("SMTP_STARTTLS", true)
    val ssl: Boolean = boolValue("SMTP_SSL", false)

    def isConfigured: Boolean = host.nonEmpty && from.nonEmpty
  }

  object Session {
    val ttlDays: Int = intValue("SESSION_TTL_DAYS", 30)
    val cookieName: String = value("SESSION_COOKIE_NAME", "muajam_session")
    val cookieSecure: Boolean = boolValue("SESSION_COOKIE_SECURE", false)
  }
}
