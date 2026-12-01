package muajam.backend.http

import zio.*
import zio.http.*

import muajam.backend.Config

object Cookies {
  def session(token: String): Cookie.Response =
    Cookie.Response(
      name = Config.Session.cookieName,
      content = token,
      path = Some(Path.root),
      isSecure = Config.Session.cookieSecure,
      isHttpOnly = true,
      maxAge = Some(
        Duration.fromJava(
          java.time.Duration.ofDays(
            Config.Session.ttlDays.toLong
          )
        )
      ),
      sameSite = Some(Cookie.SameSite.Lax)
    )

  def clear: Cookie.Response =
    Cookie.Response(
      name = Config.Session.cookieName,
      content = "",
      path = Some(Path.root),
      isSecure = Config.Session.cookieSecure,
      isHttpOnly = true,
      maxAge = Some(Duration.Zero),
      sameSite = Some(Cookie.SameSite.Lax)
    )
}
