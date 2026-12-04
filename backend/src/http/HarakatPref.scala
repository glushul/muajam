package muajam.backend.http

import zio.http.Request

object HarakatPref {
  val cookieName = "muajam_without_harakat"

  def withoutHarakat(req: Request): Boolean =
    req.cookie(cookieName).exists(_.content == "true")
}
