package muajam.backend.views

import scalatags.Text.all.*

def authView(
    email: String,
    message: Option[(String, String)]
): Frag =
  div(cls := "auth-card")(
    h2("Вход"),
    message
      .map { case (text, kind) =>
        p(
          cls := s"auth-message $kind",
          attr("role") := "status"
        )(text)
      }
      .getOrElse(frag()),
    form(
      cls := "auth-form",
      method := "post",
      action := "/auth/request-code"
    )(
      div(cls := "form-field")(
        label(cls := "form-label")("Email"),
        input(
          `type` := "email",
          cls := "text-input",
          attr("name") := "email",
          attr("autocomplete") := "email",
          attr("inputmode") := "email",
          placeholder := "you@example.com",
          value := email
        )
      ),
      div(cls := "form-field")(
        label(cls := "form-label")("Код из письма"),
        input(
          `type` := "text",
          cls := "text-input",
          attr("name") := "code",
          attr("autocomplete") := "one-time-code",
          attr("inputmode") := "numeric",
          placeholder := "123456"
        )
      ),
      p(cls := "auth-hint")(
        "Сначала получите код на почту, затем введите его и войдите."
      ),
      div(cls := "auth-actions")(
        button(
          `type` := "submit",
          cls := "btn btn-ghost",
          attr("formaction") := "/auth/request-code"
        )("Получить код"),
        button(
          `type` := "submit",
          cls := "btn btn-primary",
          attr("formaction") := "/auth/login"
        )("Войти")
      )
    )
  )
