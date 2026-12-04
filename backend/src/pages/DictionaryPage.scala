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

object DictionaryPage {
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
              run(
                Word.select
                  .join(Module)(_.module_id `=` _.id)
                  .filter(_._2.user_id `=` user.id)
                  .map(_._1)
              )
            }.map { words =>
              val query =
                req.url.queryParams.getAll("q").headOption.getOrElse("")
              val letter =
                req.url.queryParams
                  .getAll("letter")
                  .headOption
                  .filter(_.nonEmpty)

              Html.page(
                layout(
                  "Словарь — Муаджам",
                  Some(CurrentUser.from(user)),
                  NavSection.Dictionary
                )(
                  dictionaryView(
                    words
                      .sortBy(_.russian)
                      .map(Responses.wordResponse(_))
                      .distinctBy(w => (w.withoutHarakat, w.russian)),
                    query,
                    letter,
                    HarakatPref.withoutHarakat(req)
                  )
                )
              )
            }
        }
      } yield response
    }
}
