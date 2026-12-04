package muajam.backend.auth

import java.time.LocalDateTime

import muajam.backend.db.*
import muajam.backend.db.DbService.*
import muajam.backend.mailer.{Mail, MailService}
import muajam.backend.mailer.templates.verificationCode
import muajam.backend.util.TFACode
import scalasql.*
import scalasql.dbzio.*
import scalasql.dialects.PostgresDialect.*
import zio.*
import zio.http.{Cookie, Request}

object PasswordlessAuth {

  val codeTtlMinutes = 5

  private val emailPattern = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$".r

  def isEmailValid(email: String): Boolean =
    emailPattern.matches(email)

  def userAgent(req: Request): Option[String] =
    req.headers.get("User-Agent")

  private def validCode(
      user: User[Sc],
      code: String,
      now: LocalDateTime
  ): Boolean =
    user.tfa_code.exists(hash => TFACode.verify(code, hash)) &&
      user.tfa_code_expires_at.exists(_.isAfter(now))

  def requestCode(
      email: String
  ): ZIO[ZDbClient & MailService, DbException | Throwable, Unit] =
    for {
      mailer <- ZIO.service[MailService]
      _ <- withDb {
        for {
          userOpt <- run(
            User.select.filter(_.email `=` email)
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
      }
    } yield ()

  def login(
      email: String,
      code: String,
      userAgent: Option[String]
  ): ZIO[
    ZDbClient & SessionService,
    DbException | Throwable,
    Option[(User[Sc], Cookie.Response)]
  ] =
    for {
      session <- ZIO.service[SessionService]
      userOpt <- withDb {
        for {
          userOpt <- run(
            User.select.filter(_.email `=` email)
          ).map(_.headOption)
          now = LocalDateTime.now()
          authenticated <- userOpt match {
            case Some(user) if validCode(user, code, now) =>
              run(
                User
                  .update(_.id `=` user.id)
                  .set(
                    _.tfa_code := Option.empty[String],
                    _.tfa_code_expires_at := Option.empty[LocalDateTime]
                  )
              ).as(Some(user))
            case _ => ZIO.none
          }
        } yield authenticated
      }
      result <- userOpt match {
        case Some(user) =>
          session
            .createCookie(user.id, userAgent)
            .map(cookie => Some((user, cookie)))
        case None => ZIO.none
      }
    } yield result
}
