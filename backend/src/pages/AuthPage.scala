package muajam.backend.pages

import muajam.backend.auth.{PasswordlessAuth, SessionService}
import muajam.backend.http.Html
import muajam.backend.mailer.MailService
import muajam.backend.views.*
import scalasql.dbzio.ZDbClient
import zio.*
import zio.http.*

object AuthPage {

  private def render(
      email: String,
      message: Option[(String, String)] = None
  ): Response =
    Html.page(
      layout(
        "Вход — Муаджам",
        None,
        NavSection.Auth
      )(authView(email, message))
    )

  private def formValue(form: Form, name: String): String =
    form.get(name).flatMap(_.stringValue).getOrElse("").trim

  val page: Handler[SessionService, Throwable, Request, Response] =
    Handler.fromFunctionZIO[Request] { req =>
      ZIO.serviceWithZIO[SessionService](_.currentUser(req)).map {
        case Some(_) => Response.seeOther(URL.decode("/").toOption.get)
        case None    => render("")
      }
    }

  val requestCode: Handler[
    ZDbClient & MailService,
    Throwable,
    Request,
    Response
  ] =
    Handler.fromFunctionZIO[Request] { req =>
      for {
        form <- req.body
          .asURLEncodedForm
          .catchAll(_ => ZIO.succeed(Form()))
        email = formValue(form, "email")
        response <-
          if (!PasswordlessAuth.isEmailValid(email))
            ZIO.succeed(
              render(
                email,
                Some(
                  (
                    "Введите корректный email, например you@example.com.",
                    "error"
                  )
                )
              )
            )
          else
            PasswordlessAuth
              .requestCode(email)
              .as(
                render(
                  email,
                  Some(
                    (
                      s"Код отправлен на $email. Проверьте почту.",
                      "success"
                    )
                  )
                )
              )
      } yield response
    }

  val login: Handler[
    ZDbClient & SessionService,
    Throwable,
    Request,
    Response
  ] =
    Handler.fromFunctionZIO[Request] { req =>
      for {
        form <- req.body
          .asURLEncodedForm
          .catchAll(_ => ZIO.succeed(Form()))
        email = formValue(form, "email")
        code = formValue(form, "code")
        response <-
          if (!PasswordlessAuth.isEmailValid(email))
            ZIO.succeed(
              render(
                email,
                Some(
                  (
                    "Введите корректный email, например you@example.com.",
                    "error"
                  )
                )
              )
            )
          else if (code.isEmpty)
            ZIO.succeed(
              render(email, Some(("Введите код из письма.", "error")))
            )
          else
            PasswordlessAuth
              .login(email, code, PasswordlessAuth.userAgent(req))
              .map {
                case Some((_, cookie)) =>
                  Response
                    .seeOther(URL.decode("/").toOption.get)
                    .addCookie(cookie)
                case None =>
                  render(
                    email,
                    Some(
                      (
                        "Неверный или истёкший код. Запросите новый.",
                        "error"
                      )
                    )
                  )
              }
      } yield response
    }
}
