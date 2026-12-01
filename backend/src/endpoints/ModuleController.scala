package muajam.backend.endpoints

import zio.*
import zio.http.*
import zio.json.*
import scalasql.*
import scalasql.dbzio.*
import muajam.backend.auth.CurrentUser
import muajam.backend.db.*
import muajam.backend.db.DbService.*
import scalasql.dialects.PostgresDialect.*
import muajam.shared.ApiRoutes
import muajam.shared.dto.*
import muajam.backend.http.Responses
import muajam.backend.http.Util
import java.time.LocalDateTime

object ModuleController {

  private val modules
      : Handler[ZDbClient, DbException | Throwable, Request, Response] =
    Handler.fromFunctionZIO[Request] { _ =>
      for {
        user <- RequestStore.getOrFail[CurrentUser]
        response <- withDb {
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
                  .sortBy(m => m.id)
                  .desc
              )
                .map(words =>
                  Responses.moduleResponse(module, words, limit = Some(5))
                )
            }
          } yield Response.json(modulesWithWords.toJson)
        }
      } yield response
    }

  private val moduleById: Handler[
    ZDbClient,
    DbException | Throwable,
    (Int, Request),
    Response
  ] =
    Handler.fromFunctionZIO[
      (Int, Request)
    ] { case (id, _) =>
      for {
        user <- RequestStore.getOrFail[CurrentUser]
        response <- withDb {
          for {
            module <- run(
              Module.select.filter(m =>
                (m.id `=` id) && (m.user_id `=` user.id)
              )
            )
            response <- module.headOption match {
              case None =>
                ZIO.succeed(Response.status(Status.NotFound))
              case Some(module) =>
                run(
                  Word.select
                    .filter(_.module_id `=` module.id)
                    .sortBy(_.id)
                )
                  .map(words =>
                    Response.json(
                      Responses
                        .moduleResponse(module, words)
                        .toJson
                    )
                  )
            }
          } yield response
        }
      } yield response
    }

  private val postModule
      : Handler[ZDbClient, DbException | Throwable, Request, Response] =
    Handler.fromFunctionZIO[Request] { req =>
      for {
        user <- RequestStore.getOrFail[CurrentUser]
        body <- req.body.asString.catchAll(_ => ZIO.succeed(""))
        response <- body.fromJson[ModuleRequest] match {
          case Left(_) =>
            ZIO.succeed(Response.status(Status.BadRequest))
          case Right(moduleRequest) =>
            withDb {
              for {
                owned <- moduleRequest.id match {
                  case Some(id) =>
                    run(
                      Module.select
                        .filter(m => (m.id `=` id) && (m.user_id `=` user.id))
                        .map(_.id)
                    ).map(_.headOption)
                  case None => ZIO.none
                }
                response <- moduleRequest.id match {
                  case Some(_) if owned.isEmpty =>
                    ZIO.succeed(Response.status(Status.NotFound))
                  case _ =>
                    for {
                      moduleId <- moduleRequest.id match {
                        case Some(id) =>
                          run(
                            Module
                              .update(_.id `=` id)
                              .set(_.name := moduleRequest.name)
                          ).as(id)
                        case None =>
                          run(
                            Module.insert
                              .values(
                                Module(
                                  id = 0,
                                  name = moduleRequest.name,
                                  created_at = LocalDateTime.now(),
                                  user_id = user.id
                                )
                              )
                              .skipColumns(_.id)
                              .returning(_.id)
                              .single
                          )
                      }
                      existingIds <- run(
                        Word.select
                          .filter(_.module_id `=` moduleId)
                          .map(_.id)
                      )
                      _ <- ZIO.foreachDiscard(moduleRequest.words) { word =>
                        word.id match {
                          case Some(id) =>
                            run(
                              Word
                                .update(w =>
                                  (w.id `=` id) &&
                                    (w.module_id `=` moduleId)
                                )
                                .set(
                                  _.arabic := word.arabic,
                                  _.russian := word.russian,
                                  _.plural := word.plural
                                )
                            )
                          case None =>
                            run(
                              Word.insert
                                .values(
                                  Word(
                                    id = 0,
                                    arabic = word.arabic,
                                    russian = word.russian,
                                    plural = word.plural,
                                    module_id = moduleId,
                                    created_at = LocalDateTime.now()
                                  )
                                )
                                .skipColumns(_.id)
                            )
                        }
                      }
                      keptIds = moduleRequest.words.flatMap(_.id).toSet
                      removedIds = existingIds.filterNot(keptIds.contains)
                      _ <- ZIO.foreachDiscard(removedIds) { wordId =>
                        run(
                          Word.delete(w =>
                            (w.id `=` wordId) && (w.module_id `=` moduleId)
                          )
                        )
                      }
                    } yield Response.status(Status.Ok)
                }
              } yield response
            }
        }
      } yield response
    }

  def routes: Routes[ZDbClient, DbException | Throwable] = {
    Routes(
      Method.GET / Util.pathCodec(ApiRoutes.modules) -> modules,
      Method.GET / Util.pathCodec(ApiRoutes.modules) / int(
        "id"
      ) -> moduleById,
      Method.POST / Util.pathCodec(ApiRoutes.modules) -> postModule
    )
  }
}
