package muajam.backend.endpoints

import zio.http.*
import muajam.shared.ApiRoutes
import scalasql.dbzio.*
import muajam.backend.auth.CurrentUser
import muajam.backend.db.*
import muajam.backend.db.DbService.*
import scalasql.dialects.PostgresDialect.*
import scalasql.*
import zio.*
import zio.json.*
import muajam.backend.http.Util
import muajam.backend.http.Responses

object WordController {

  private val words
      : Handler[ZDbClient, DbException | Throwable, Request, Response] =
    Handler.fromFunctionZIO[Request] { _ =>
      for {
        user <- RequestStore.getOrFail[CurrentUser]
        response <- withDb {
          for {
            words <- run(
              Word.select
                .join(Module)(_.module_id `=` _.id)
                .filter(_._2.user_id `=` user.id)
                .map(_._1)
            )
            response = Response.json(
              words
                .sortBy(_.russian)
                .map(Responses.wordResponse(_))
                .distinctBy(w => (w.withoutHarakat, w.russian))
                .toJson
            )
          } yield response
        }
      } yield response
    }

  def routes: Routes[ZDbClient, DbException | Throwable] = {
    Routes(
      Method.GET / Util.pathCodec(ApiRoutes.words) -> words
    )
  }
}
