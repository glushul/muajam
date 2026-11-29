package muajam.frontend.views.pages

import org.scalajs.dom
import org.scalajs.dom.document
import scalatags.JsDom.all.*

def notFound(
    target: dom.HTMLElement,
    title: String
): Unit = {
  document.title = "Муаджам"
  target.innerHTML = ""
  target.appendChild(
    div(cls := "empty-state")(
      h2(title),
      a(href := "#/", cls := "back-link")("← Все модули")
    ).render
  )
}
