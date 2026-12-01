package muajam.backend.endpoints

import zio.*
import zio.http.*
import zio.json.*
import scalasql.*
import scalasql.dbzio.*
import scalasql.dialects.PostgresDialect.*

import muajam.backend.auth.SessionService
import muajam.backend.db.*
import muajam.backend.db.DbService.*
import muajam.backend.http.Util
import muajam.backend.mailer.{Mail, MailService}
import muajam.backend.mailer.templates.verificationCode
import muajam.backend.util.TFACode
import muajam.shared.ApiRoutes
import muajam.shared.dto.{AuthCodeRequest, AuthLoginRequest, AuthUserResponse}

import java.time.LocalDateTime

object AuthControler {

  private val codeTtlMinutes = 5
  private val emailPattern = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$".r

  private def userAgent(req: Request): Option[String] =
    req.headers.get("User-Agent")

  private def validCode(
      user: User[Sc],
      code: String,
      now: LocalDateTime
  ): Boolean =
    user.tfa_code.exists(hash => TFACode.verify(code, hash)) &&
      user.tfa_code_expires_at.exists(_.isAfter(now))

  private val requestCode: Handler[
    ZDbClient & MailService,
    DbException | Throwable,
    Request,
    Response
  ] =
    Handler.fromFunctionZIO[Request] { req =>
      for {
        mailer <- ZIO.service[MailService]
        body <- req.body.asString.catchAll(_ => ZIO.succeed(""))
        response <- body.fromJson[AuthCodeRequest] match {
          case Left(_) =>
            ZIO.succeed(Response.status(Status.BadRequest))
          case Right(request) if !emailPattern.matches(request.email) =>
            ZIO.succeed(Response.status(Status.BadRequest))
          case Right(request) =>
            withDb {
              for {
                userOpt <- run(
                  User.select.filter(_.email `=` request.email)
                ).map(_.headOption)
                now = LocalDateTime.now()
                _ <- userOpt match {
                  case None => ZIO.unit
                  case Some(user)
                      if user.tfa_code_expires_at.exists(
                        _.isAfter(
                          now.plusMinutes((codeTtlMinutes - 1).toLong)
                        )
                      ) =>
                    ZIO.unit
                  case Some(user) =>
                    val code = TFACode.generate()
                    for {
                      _ <- run(
                        User
                          .update(_.id `=` user.id)
                          .set(
                            _.tfa_code := Some(TFACode.hash(code)),
                            _.tfa_code_expires_at :=
                              Some(now.plusMinutes(codeTtlMinutes.toLong))
                          )
                      )
                      _ <- mailer
                        .send(
                          Mail(
                            to = Seq(user.email),
                            subject = "Код для входа в Муаджам",
                            body = verificationCode(code, codeTtlMinutes)
                          )
                        )
                        .catchAll(error =>
                          ZIO.logErrorCause(
                            s"Не удалось отправить код на ${user.email}",
                            Cause.fail(error)
                          )
                        )
                    } yield ()
                }
              } yield ()
            }.as(Response.status(Status.Ok))
        }
      } yield response
    }

  private val login: Handler[
    ZDbClient & SessionService,
    DbException | Throwable,
    Request,
    Response
  ] =
    Handler.fromFunctionZIO[Request] { req =>
      for {
        session <- ZIO.service[SessionService]
        body <- req.body.asString.catchAll(_ => ZIO.succeed(""))
        response <- body.fromJson[AuthLoginRequest] match {
          case Left(_) =>
            ZIO.succeed(Response.status(Status.BadRequest))
          case Right(request) =>
            withDb {
              for {
                userOpt <- run(
                  User.select.filter(_.email `=` request.email)
                ).map(_.headOption)
                now = LocalDateTime.now()
                authenticated <- userOpt match {
                  case Some(user) if validCode(user, request.code, now) =>
                    for {
                      _ <- run(
                        User
                          .update(_.id `=` user.id)
                          .set(
                            _.tfa_code := Option.empty[String],
                            _.tfa_code_expires_at :=
                              Option.empty[LocalDateTime]
                          )
                      )
                      cookie <- session.createCookie(
                        user.id,
                        userAgent(req)
                      )
                    } yield Some((user, cookie))
                  case _ => ZIO.none
                }
              } yield authenticated
            }.map {
              case Some((user, cookie)) =>
                Response
                  .json(AuthUserResponse(user.name, user.email).toJson)
                  .addCookie(cookie)
              case None =>
                Response.status(Status.Unauthorized)
            }
        }
      } yield response
    }

  private val logout: Handler[
    SessionService,
    Throwable,
    Request,
    Response
  ] =
    Handler.fromFunctionZIO[Request] { req =>
      ZIO
        .serviceWithZIO[SessionService](_.logout(req))
        .map(cookie => Response.status(Status.Ok).addCookie(cookie))
    }

  private val me: Handler[
    SessionService,
    Throwable,
    Request,
    Response
  ] =
    Handler.fromFunctionZIO[Request] { req =>
      ZIO
        .serviceWithZIO[SessionService](_.currentUser(req))
        .map {
          case Some(user) =>
            Response.json(
              AuthUserResponse(user.name, user.email).toJson
            )
          case None => Response.status(Status.Unauthorized)
        }
    }

  def routes: Routes[
    ZDbClient & MailService & SessionService,
    DbException | Throwable
  ] = {
    Routes(
      Method.POST / Util.pathCodec(
        ApiRoutes.authRequestCode
      ) -> requestCode,
      Method.POST / Util.pathCodec(ApiRoutes.authLogin) -> login,
      Method.POST / Util.pathCodec(ApiRoutes.authLogout) -> logout,
      Method.GET / Util.pathCodec(ApiRoutes.authMe) -> me
    )
  }
}
