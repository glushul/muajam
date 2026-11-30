package muajam.backend.endpoints

import zio.*
import zio.http.*
import zio.json.*
import scalasql.dbzio.*
import muajam.backend.db.*
import scalasql.dialects.PostgresDialect.*
import muajam.shared.dto.AuthCodeRequest
import muajam.backend.mailer.*
import muajam.backend.mailer.templates.layout
import scalatags.Text.all.*
import muajam.backend.http.Util
import muajam.shared.ApiRoutes
import muajam.backend.util.TFACode
import java.time.LocalDateTime

object AuthControler {
  def authRequestCode: Handler[
    MailService & ZDbClient,
    DbException | Throwable,
    Request,
    Response
  ] =
    Handler.fromFunctionZIO[Request] { (req) =>
      for {
        body <- req.body.asString.catchAll(_ => ZIO.succeed(""))
        _ <- ZIO.log(body)
        mailer <- ZIO.service[MailService]
        response <- body.fromJson[AuthCodeRequest] match {
          case Left(_) =>
            ZIO.succeed(Response.status(Status.BadRequest))
          case Right(authCodeRequest) =>
            withDb {
              for {
                user <- run(
                  User.select.filter(_.email `=` authCodeRequest.email).head
                )
                code = TFACode.generate()
                hashedCode = TFACode.hash(code)
                _ <- run(
                  User
                    .update(_.id `=` user.id)
                    .set(
                      _.tfa_code := Some(hashedCode),
                      _.tfa_code_expires_at := Some(
                        LocalDateTime
                          .now()
                          .plusMinutes(5)
                      )
                    )
                )
                _ <- mailer.send(
                  Mail(
                    to = Seq(user.email),
                    subject = "Авторизация",
                    body = layout(p(s"Ваш код - ${code}"))
                  )
                )
              } yield user
            }.as(Response.status(Status.Ok))
        }
      } yield response
    }

  def routes: Routes[ZDbClient & MailService, DbException | Throwable] = {
    Routes(
      Method.POST / Util.pathCodec(ApiRoutes.authRequestCode) -> authRequestCode
    )
  }
}
