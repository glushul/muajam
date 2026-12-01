package muajam.shared

object ApiRoutes {
  val modules: String = "/api/modules"

  def module(id: Int): String = s"$modules/$id"

  val words: String = "/api/words"

  private val auth: String = "/api/auth"
  val authRequestCode: String = s"$auth/request-code"
  val authLogin: String = s"$auth/login"
  val authLogout: String = s"$auth/logout"
  val authMe: String = s"$auth/me"
}
