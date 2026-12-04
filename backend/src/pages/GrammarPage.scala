package muajam.backend.pages

import muajam.backend.auth.{CurrentUser, SessionService}
import muajam.backend.http.Html
import muajam.backend.views.*
import zio.*
import zio.http.*

object GrammarPage {
  val handler: Handler[
    SessionService,
    Throwable,
    Request,
    Response
  ] =
    Handler.fromFunctionZIO[Request] { req =>
      for {
        session <- ZIO.service[SessionService]
        userOpt <- session.currentUser(req)
        response <- userOpt match {
          case None =>
            ZIO.succeed(
              Response.seeOther(URL.decode("/auth").toOption.get)
            )
          case Some(user) =>
            ZIO.succeed(
              Html.page(
                layout(
                  "Грамматика — Муаджам",
                  Some(CurrentUser.from(user)),
                  NavSection.Grammar
                )(grammarView)
              )
            )
        }
      } yield response
    }
}
