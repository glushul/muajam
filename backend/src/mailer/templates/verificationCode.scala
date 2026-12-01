package muajam.backend.mailer.templates

import scalatags.Text.all.*

def verificationCode(code: String, minutes: Int = 5): Frag =
  div(
    p(
      style := "margin:0 0 8px;font-size:16px;font-weight:600;color:#24221a;"
    )("Код для входа"),
    p(
      style :=
        "margin:0 0 20px;font-size:14px;line-height:1.6;color:#4a4638;"
    )(
      "Введите этот код на странице входа в Муаджам. " +
        "Никому его не сообщайте."
    ),
    table(
      attr("role") := "presentation",
      attr("width") := "100%",
      attr("cellpadding") := "0",
      attr("cellspacing") := "0",
      attr("border") := "0",
      style := "margin:0 0 20px;"
    )(
      tr(
        td(attr("align") := "center")(
          div(
            style :=
              "display:inline-block;padding:16px 30px;" +
                "border:1px solid #d6dcc4;border-radius:14px;" +
                "background-color:#e8ecd9;color:#3f4d22;" +
                "font-family:ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;" +
                "font-size:32px;font-weight:700;letter-spacing:8px;line-height:1;"
          )(code)
        )
      )
    ),
    p(
      style :=
        "margin:0 0 20px;font-size:14px;line-height:1.6;color:#4a4638;"
    )(s"Код действует $minutes ${minutesLabel(minutes)}."),
    p(
      style := "margin:0;font-size:13px;line-height:1.6;color:#6f6a58;"
    )(
      "Если вы не запрашивали вход, просто проигнорируйте это письмо — " +
        "доступ к аккаунту не изменится."
    )
  )

private def minutesLabel(minutes: Int): String = {
  val mod10 = minutes % 10
  val mod100 = minutes % 100
  if (mod10 == 1 && mod100 != 11) "минуту"
  else if (mod10 >= 2 && mod10 <= 4 && (mod100 < 12 || mod100 > 14))
    "минуты"
  else "минут"
}
