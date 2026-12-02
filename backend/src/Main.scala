package muajam.backend

import zio.{Config => _, *}
import zio.http.*
import scalasql.dbzio.ZDbClient
import muajam.backend.endpoints.*
import muajam.backend.auth.{AuthMiddleware, SessionService}
import muajam.backend.mailer.MailService
import muajam.backend.db.DbService

object Main extends ZIOAppDefault {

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

    (static ++ protectedRoutes ++ AuthController.routes)
      .handleErrorCauseZIO(cause =>
        ZIO.logErrorCause(cause).as(Response.status(Status.InternalServerError))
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
