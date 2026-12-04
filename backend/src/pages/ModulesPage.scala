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

object ModulesPage {
  val handler: Handler[
    ZDbClient & SessionService,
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
            withDb {
              for {
                modules <- run(
                  Module.select
                    .filter(_.user_id `=` user.id)
                    .sortBy(m => m.id)
                    .desc
                )
                modulesWithWords <- ZIO.foreach(modules) { module =>
                  run(
                    Word.select
                      .filter(_.module_id `=` module.id)
                      .sortBy(_.id)
                      .desc
                  ).map(words =>
                    Responses.moduleResponse(module, words, limit = Some(5))
                  )
                }
              } yield modulesWithWords
            }.map { modulesWithWords =>
              Html.page(
                layout(
                  "Мои модули — Муаджам",
                  Some(CurrentUser.from(user)),
                  NavSection.Modules
                )(modulesView(modulesWithWords, HarakatPref.withoutHarakat(req)))
              )
            }
        }
      } yield response
    }
}
