package muajam.backend.pages

import muajam.backend.auth.{CurrentUser, SessionService}
import muajam.backend.db.*
import muajam.backend.db.DbService.{run, withDb}
import muajam.backend.http.Html
import muajam.backend.views.*
import scalasql.*
import scalasql.dbzio.*
import scalasql.dialects.PostgresDialect.*
import zio.*
import zio.http.*

object StudyPage {
  val handler: Handler[
    ZDbClient & SessionService,
    Throwable,
    (Int, Request),
    Response
  ] =
    Handler.fromFunctionZIO[(Int, Request)] { case (id, req) =>
      for {
        session <- ZIO.service[SessionService]
        userOpt <- session.currentUser(req)
        response <- userOpt match {
          case None =>
            ZIO.succeed(
              Response.seeOther(URL.decode("/auth").toOption.get)
            )
          case Some(user) =>
            withDb {
              run(
                Module.select.filter(m =>
                  (m.id `=` id) && (m.user_id `=` user.id)
                )
              ).map(_.headOption)
            }.map {
              case Some(module) =>
                Html.page(
                  layout(
                    s"Учить: ${module.name} — Муаджам",
                    Some(CurrentUser.from(user)),
                    NavSection.Modules
                  )(studyView(module.id))
                )
              case None =>
                Html.page(
                  layout(
                    "Модуль не найден — Муаджам",
                    Some(CurrentUser.from(user)),
                    NavSection.Modules
                  )(moduleNotFoundView),
                  Status.NotFound
                )
            }
        }
      } yield response
    }
}
