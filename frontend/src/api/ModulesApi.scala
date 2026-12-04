package muajam.frontend.api

import muajam.shared.api.ApiRoutes
import muajam.shared.dto.*
import org.scalajs.dom

object ModulesApi {
  private def redirectToAuth(): Unit =
    dom.window.location.href = "/auth"

  private val moduleCache =
    scala.collection.mutable.Map.empty[Int, ModuleResponse]

  def loadModule(
      id: Int,
      onLoaded: Option[ModuleResponse] => Unit,
      onError: String => Unit
  ): Unit =
    moduleCache.get(id) match {
      case Some(module) =>
        onLoaded(Some(module))
      case None =>
        Http.getJson[ModuleResponse](
          ApiRoutes.module(id),
          module => {
            moduleCache.update(id, module)
            onLoaded(Some(module))
          },
          onNotFound = () => onLoaded(None),
          onError = onError,
          onUnauthorized = () => redirectToAuth()
        )
    }

  def saveModule(
      request: ModuleRequest,
      onSaved: () => Unit,
      onError: String => Unit
  ): Unit = {
    Http.sendJson(
      ApiRoutes.modules,
      request,
      () => {
        moduleCache.clear()
        onSaved()
      },
      onError,
      onUnauthorized = () => redirectToAuth()
    )
  }
}
