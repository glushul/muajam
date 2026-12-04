package muajam.backend.views

import muajam.backend.auth.CurrentUser
import scalatags.Text.all.*

enum NavSection { case Modules, Dictionary, Grammar, Auth }

private val styles = Seq(
  "/css/base.css",
  "/css/layout/page.css",
  "/css/layout/header.css",
  "/css/ui/utilities.css",
  "/css/ui/buttons.css",
  "/css/ui/forms.css",
  "/css/ui/auth.css",
  "/css/ui/badges.css",
  "/css/ui/toggle.css",
  "/css/ui/keyboard-help.css",
  "/css/modules/cards.css",
  "/css/modules/view.css",
  "/css/modules/word-cards.css",
  "/css/modules/form.css",
  "/css/modules/study.css",
  "/css/dictionary.css",
  "/css/content/plural.css",
  "/css/content/empty.css",
  "/css/content/markdown.css",
  "/css/layout/responsive.css"
)

def layout(
    titleText: String,
    user: Option[CurrentUser],
    active: NavSection
)(bodyContent: Frag): Frag = {
  val headContent: Seq[Frag] =
    Seq(
      meta(charset := "utf-8"),
      meta(
        name := "viewport",
        attr("content") := "width=device-width, initial-scale=1"
      ),
      tag("title")(titleText),
      link(
        rel := "icon",
        `type` := "image/png",
        href := "/images/logo.png"
      ),
      link(rel := "manifest", href := "/manifest.webmanifest")
    ) ++
      styles.map(css => link(rel := "stylesheet", href := css)) ++
      Seq(script(`type` := "module", src := "/main.js"))

  html(lang := "ru")(
    head(headContent*),
    body(
      tag("main")(id := "app", attr("data-ssr") := "true")(
        div(cls := "page")(
          div(id := "site-header")(layoutHeader(user, active)),
          div(id := "content")(bodyContent)
        ),
        div(id := "client-widgets")
      )
    )
  )
}

def layoutHeader(user: Option[CurrentUser], active: NavSection): Frag =
  div(cls := "hero")(
    h1(cls := "hero-title")(
      a(
        href := "/",
        cls := "hero-title-link",
        attr("aria-label") := "Муаджам — к списку модулей"
      )(
        img(src := "/images/logo.png", cls := "hero-logo", alt := ""),
        span(cls := "hero-title-text")("Муаджам")
      )
    ),
    tag("nav")(cls := "nav")(
      navLink("Модули", "/", active == NavSection.Modules),
      navLink(
        "Словарь",
        "/dictionary",
        active == NavSection.Dictionary
      ),
      navLink(
        "Грамматика",
        "/grammar",
        active == NavSection.Grammar
      ),
      user match {
        case Some(currentUser) =>
          div(cls := "nav-user")(
            span(cls := "nav-user-name")(currentUser.name),
            form(method := "post", action := "/logout")(
              button(`type` := "submit", cls := "btn btn-ghost btn-sm")(
                "Выйти"
              )
            )
          )
        case None =>
          a(
            href := "/auth",
            cls :=
              (if (active == NavSection.Auth)
                 "btn btn-primary btn-sm nav-auth"
               else "btn btn-ghost btn-sm nav-auth"),
            attr("aria-label") := "Войти в аккаунт"
          )("Войти")
      }
    )
  )

private def navLink(
    label: String,
    hrefValue: String,
    isActive: Boolean
): Frag =
  a(
    href := hrefValue,
    cls := (if (isActive) "nav-link active" else "nav-link")
  )(label)
