package muajam.shared.api

object ApiRoutes {
  private val base = "/api"

  val modules: String = s"$base/modules"

  def module(id: Int): String = s"$modules/$id"

  val words: String = s"$base/words"

  val authRequestCode: String = s"$base/auth/request-code"
  val authLogin: String = s"$base/auth/login"
  val authLogout: String = s"$base/auth/logout"
  val authMe: String = s"$base/auth/me"
}
