package muajam.shared.api

object ApiRoutes {
  private val base = "/api"

  val modules: String = s"$base/modules"

  def module(id: Int): String = s"$modules/$id"
}
