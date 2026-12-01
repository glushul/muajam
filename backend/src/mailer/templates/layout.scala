package muajam.backend.mailer.templates

import scalatags.Text.all.*

private val fontStack =
  "-apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif"

def layout(content: Frag): Frag =
  html(
    attr("lang") := "ru",
    head(
      meta(attr("charset") := "utf-8"),
      meta(
        attr("name") := "viewport",
        attr("content") := "width=device-width, initial-scale=1"
      ),
      tag("title")("Муаджам")
    ),
    body(
      style := s"margin:0;padding:0;background-color:#f6f4ec;font-family:$fontStack;"
    )(
      div(
        style :=
          "display:none;max-height:0;overflow:hidden;opacity:0;color:transparent;"
      )("Код для входа в Муаджам"),
      table(
        attr("role") := "presentation",
        attr("width") := "100%",
        attr("cellpadding") := "0",
        attr("cellspacing") := "0",
        attr("border") := "0",
        style := "background-color:#f6f4ec;padding:32px 12px;"
      )(
        tr(
          td(attr("align") := "center")(
            table(
              attr("role") := "presentation",
              attr("width") := "100%",
              attr("cellpadding") := "0",
              attr("cellspacing") := "0",
              attr("border") := "0",
              style :=
                "width:100%;max-width:520px;background-color:#fffdf7;" +
                  "border:1px solid #e3ded0;border-radius:16px;overflow:hidden;"
            )(
              tr(
                td(
                  style :=
                    "padding:28px 32px 20px;border-bottom:1px solid #e3ded0;"
                )(
                  table(
                    attr("role") := "presentation",
                    attr("cellpadding") := "0",
                    attr("cellspacing") := "0",
                    attr("border") := "0"
                  )(
                    tr(
                      td(style := "padding-right:10px;vertical-align:middle;")(
                        // заменить на иконку
                        div(
                          style :=
                            "width:36px;height:36px;line-height:36px;" +
                              "text-align:center;border-radius:10px;" +
                              "background-color:#5b6e2f;color:#fffdf7;" +
                              "font-size:18px;font-weight:700;"
                        )("م")
                      ),
                      td(
                        style :=
                          "vertical-align:middle;font-size:20px;" +
                            "font-weight:700;color:#24221a;letter-spacing:-0.01em;"
                      )("Муаджам")
                    )
                  )
                )
              ),
              tr(td(style := "padding:24px 32px 32px;")(content)),
              tr(
                td(
                  style :=
                    "padding:16px 32px 24px;border-top:1px solid #e3ded0;" +
                      "background-color:#faf8f1;"
                )(
                  p(
                    style :=
                      "margin:0 0 4px;font-size:13px;font-weight:600;color:#5b6e2f;"
                  )("Муаджам"),
                  p(
                    style :=
                      "margin:0;font-size:12px;line-height:1.5;color:#6f6a58;"
                  )(
                    "Словарь арабских слов. Письмо отправлено автоматически — " +
                      "отвечать на него не нужно."
                  )
                )
              )
            )
          )
        )
      )
    )
  )
