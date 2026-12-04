package muajam.frontend

import muajam.frontend.utils.HarakatPrefs
import muajam.frontend.views.components.keyboardHelp
import muajam.frontend.widgets.{applyHarakatPreference, harakatToggle, ModuleEditor, studyWidget}
import org.scalajs.dom

object Ssr {
  def start(): Unit = {
    HarakatPrefs.migrateToCookie()
    mountFloatingWidgets()
    mountPageWidgets()
    applyHarakatPreference()
  }

  private def mountFloatingWidgets(): Unit =
    Option(dom.document.getElementById("client-widgets")).foreach { target =>
      target.appendChild(harakatToggle().render)
      target.appendChild(keyboardHelp().render)
    }

  private def mountPageWidgets(): Unit =
    dom.document.querySelectorAll("[data-widget]").foreach {
      case element: dom.HTMLElement =>
        element.getAttribute("data-widget") match {
          case "module-editor" => ModuleEditor.mount(element)
          case "study" =>
            Option(element.getAttribute("data-module-id"))
              .flatMap(_.toIntOption)
              .foreach(id => studyWidget(element, id))
          case _ => ()
        }
      case _ => ()
    }
}
