package muajam.frontend.views

import org.scalajs.dom
import scalatags.JsDom.TypedTag
import scalatags.JsDom.all.*
import muajam.frontend.App
import muajam.frontend.Route
import muajam.frontend.utils.HarakatPrefs
import muajam.frontend.utils.AuthState
import muajam.frontend.views.components.keyboardHelp

private def navLink(
    label: String,
    href: String,
    isActive: Boolean
): TypedTag[dom.HTMLAnchorElement] =
  a(
    scalatags.JsDom.all.href := href,
    cls := (if (isActive) "nav-link active" else "nav-link")
  )(label)

def layout: TypedTag[dom.HTMLDivElement] =
  div(cls := "page")(
    div(id := "site-header")(renderHeader(Route.current)),
    div(id := "content"),
    harakatToggle(),
    keyboardHelp()
  )

private def harakatToggle(): TypedTag[dom.HTMLDivElement] = {
  val withoutHarakat = HarakatPrefs.withoutHarakat

  val withButton = button(
    `type` := "button",
    cls :=
      (if (withoutHarakat) "segmented-switch-btn"
       else "segmented-switch-btn active"),
    attr("aria-pressed") := (!withoutHarakat).toString,
    attr("aria-label") := "Показывать слова с огласовками"
  )("Огласовки").render

  val withoutButton = button(
    `type` := "button",
    cls :=
      (if (withoutHarakat) "segmented-switch-btn active"
       else "segmented-switch-btn"),
    attr("aria-pressed") := withoutHarakat.toString,
    attr("aria-label") := "Показывать слова без огласовок"
  )("Без").render

  def apply(withoutHarakat: Boolean): Unit = {
    HarakatPrefs.setWithoutHarakat(withoutHarakat)
    val withActive = !withoutHarakat
    withButton.classList.toggle("active", withActive)
    withButton.setAttribute("aria-pressed", withActive.toString)
    withoutButton.classList.toggle("active", withoutHarakat)
    withoutButton.setAttribute("aria-pressed", withoutHarakat.toString)
    if (!HarakatPrefs.notifyChanged()) App.rerender()
  }

  withButton.addEventListener(
    "click",
    (_: dom.Event) => if (HarakatPrefs.withoutHarakat) apply(false)
  )
  withoutButton.addEventListener(
    "click",
    (_: dom.Event) => if (!HarakatPrefs.withoutHarakat) apply(true)
  )

  div(
    cls := "harakat-toggle segmented-switch",
    attr("role") := "group",
    attr("aria-label") := "Огласовки"
  )(withButton, withoutButton)
}

def renderHeader(page: Route.ClientRoute): TypedTag[dom.HTMLDivElement] = {
  val modulesActive = page match {
    case Route.ModulesPage | _: Route.ModulePage | Route.NewModulePage |
        _: Route.EditModulePage | _: Route.StudyModulePage =>
      true
    case _ => false
  }

  div(cls := "hero")(
    h1(cls := "hero-title")(
      a(
        href := Route.ModulesPage.href,
        cls := "hero-title-link",
        attr("aria-label") := "Муаджам — к списку модулей"
      )(
        img(
          src := "images/logo.png",
          alt := "",
          cls := "hero-logo"
        ),
        span(cls := "hero-title-text")("Муаджам")
      )
    ),
    tag("nav")(cls := "nav")(
      navLink(
        "Модули",
        Route.ModulesPage.href,
        isActive = modulesActive
      ),
      navLink(
        "Словарь",
        Route.DictionaryPage.href,
        isActive = page == Route.DictionaryPage
      ),
      navLink(
        "Грамматика",
        Route.GrammarPage.href,
        isActive = page == Route.GrammarPage
      ),
      AuthState.current match {
        case Some(user) =>
          div(cls := "nav-user")(
            span(cls := "nav-user-name")(user.name),
            button(
              `type` := "button",
              cls := "btn btn-ghost btn-sm",
              onclick := { (_: dom.Event) => AuthState.logout() }
            )("Выйти")
          )
        case None =>
          a(
            href := Route.AuthPage.href,
            cls :=
              (if (page == Route.AuthPage) "btn btn-primary btn-sm nav-auth"
               else "btn btn-ghost btn-sm nav-auth"),
            attr("aria-label") := "Войти в аккаунт"
          )("Войти")
      }
    )
  )
}
