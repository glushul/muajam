package muajam.frontend.views.pages

import org.scalajs.dom
import org.scalajs.dom.document
import scalatags.JsDom.all.*
import muajam.frontend.Route

def notFound(
    target: dom.HTMLElement,
    title: String
): Unit = {
  document.title = "Муаджам"
  target.innerHTML = ""
  target.appendChild(
    div(cls := "empty-state")(
      h2(title),
      a(href := Route.ModulesPage.href, cls := "back-link")("← Все модули")
    ).render
  )
}
