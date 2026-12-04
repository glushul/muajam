package muajam.backend

import zio.{Config => _, *}
import zio.http.*
import scalasql.dbzio.ZDbClient
import muajam.backend.endpoints.*
import muajam.backend.pages.{AuthPage, DictionaryPage, GrammarPage, ModuleEditorPage, ModulePage, ModulesPage, StudyPage}
import muajam.backend.auth.{AuthMiddleware, SessionService}
import muajam.backend.mailer.MailService
import muajam.backend.db.DbService

object Main extends ZIOAppDefault {

  val pages: Routes[ZDbClient & MailService & SessionService, Throwable] = {
    val logoutPage = Handler.fromFunctionZIO[Request] { req =>
      ZIO.serviceWithZIO[SessionService](_.logout(req)).map { cookie =>
        Response
          .seeOther(URL.decode("/").toOption.get)
          .addCookie(cookie)
      }
    }

    Routes(
      Method.GET / "" -> ModulesPage.handler,
      Method.GET / "modules" / "new" -> ModuleEditorPage.newPage,
      Method.GET / "modules" / int("id") -> ModulePage.handler,
      Method.GET / "modules" / int("id") / "edit" -> ModuleEditorPage.editPage,
      Method.GET / "modules" / int("id") / "study" -> StudyPage.handler,
      Method.GET / "dictionary" -> DictionaryPage.handler,
      Method.GET / "grammar" -> GrammarPage.handler,
      Method.GET / "auth" -> AuthPage.page,
      Method.POST / "auth" / "request-code" -> AuthPage.requestCode,
      Method.POST / "auth" / "login" -> AuthPage.login,
      Method.POST / "logout" -> logoutPage
    )
  }

  val static = {
    Routes.serveResources(Path.root, "public")
  }

  def routes: Routes[
    ZDbClient & MailService & SessionService,
    Response
  ] = {
    val protectedRoutes =
      ModuleController.routes @@ AuthMiddleware.authenticated

    (pages ++ static ++ protectedRoutes)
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
