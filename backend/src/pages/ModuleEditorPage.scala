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

object ModuleEditorPage {

  val newPage: Handler[SessionService, Throwable, Request, Response] =
    Handler.fromFunctionZIO[Request] { req =>
      ZIO.serviceWithZIO[SessionService](_.currentUser(req)).map {
        case Some(user) =>
          Html.page(
            layout(
              "Новый модуль — Муаджам",
              Some(CurrentUser.from(user)),
              NavSection.Modules
            )(moduleEditorView(None, None))
          )
        case None =>
          Response.seeOther(URL.decode("/auth").toOption.get)
      }
    }

  val editPage: Handler[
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
                val wordId =
                  req.url.queryParams
                    .getAll("word")
                    .headOption
                    .flatMap(_.toIntOption)

                Html.page(
                  layout(
                    s"${module.name} — редактирование",
                    Some(CurrentUser.from(user)),
                    NavSection.Modules
                  )(moduleEditorView(Some(module.id), wordId))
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
