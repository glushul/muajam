package muajam.backend

import zio.{Config => _, *}
import zio.http.*
import scalasql.dbzio.{DbException, ZDbClient}
import muajam.backend.endpoints.*
import muajam.backend.auth.{AuthMiddleware, SessionService}
import muajam.backend.mailer.MailService
import muajam.backend.db.DbService

object Main extends ZIOAppDefault {

  def errorHandler(cause: Cause[Any]): Response =
    cause.failureOption match {
      case Some(_: DbException) =>
        Response.status(Status.InternalServerError)
      case _ => Response.status(Status.NotFound)
    }

  val index: Route[Any, Throwable] = {
    Method.GET / "" ->
      Handler
        .fromResource("public/index.html")
  }

  val static = {
    Routes.serveResources(Path.root, "public") ++ Routes(index)
  }

  def routes: Routes[
    ZDbClient & MailService & SessionService,
    Response
  ] = {
    val protectedRoutes =
      (ModuleController.routes ++ WordController.routes) @@ AuthMiddleware.authenticated

    (static ++ protectedRoutes ++ AuthControler.routes)
      .handleErrorCauseZIO(cause =>
        ZIO.logErrorCause(cause).as(errorHandler(cause))
      )
  }

  def run =
    ZIO.scoped {
      Server
        .serve(routes)
        .provide(
          Server.defaultWithPort(Config.httpPort),
          DbService.live,
          MailService.live,
          SessionService.live
        )
    }
}
