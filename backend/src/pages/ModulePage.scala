package muajam.backend.pages

import muajam.backend.auth.{CurrentUser, SessionService}
import muajam.backend.db.*
import muajam.backend.db.DbService.{run, withDb}
import muajam.backend.http.{HarakatPref, Html, Responses}
import muajam.backend.views.*
import scalasql.*
import scalasql.dbzio.*
import scalasql.dialects.PostgresDialect.*
import zio.*
import zio.http.*

object ModulePage {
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
              for {
                moduleOpt <- run(
                  Module.select.filter(m =>
                    (m.id `=` id) && (m.user_id `=` user.id)
                  )
                ).map(_.headOption)
                result <- moduleOpt match {
                  case None => ZIO.none
                  case Some(module) =>
                    run(
                      Word.select
                        .filter(_.module_id `=` module.id)
                        .sortBy(_.id)
                    ).map(words =>
                      Some(Responses.moduleResponse(module, words))
                    )
                }
              } yield result
            }.map {
              case Some(module) =>
                Html.page(
                  layout(
                    s"${module.name} — Муаджам",
                    Some(CurrentUser.from(user)),
                    NavSection.Modules
                  )(moduleView(module, HarakatPref.withoutHarakat(req)))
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
