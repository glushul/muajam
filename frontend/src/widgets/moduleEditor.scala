package muajam.frontend.widgets

import muajam.frontend.api.ModulesApi
import muajam.frontend.views.components.moduleForm
import org.scalajs.dom
import scalatags.JsDom.all.*

object ModuleEditor {
  def mount(target: dom.HTMLElement): Unit = {
    val moduleId =
      Option(target.getAttribute("data-module-id")).flatMap(_.toIntOption)
    val wordId =
      Option(target.getAttribute("data-word-id")).flatMap(_.toIntOption)

    def openEditor(module: dom.HTMLElement): Unit =
      moduleId match {
        case None =>
          moduleForm(
            module,
            None,
            onCancel = () => dom.window.location.href = "/",
            onSave = (request, reportError) =>
              ModulesApi.saveModule(
                request,
                onSaved = () => dom.window.location.href = "/",
                onError = reportError
              ),
            focusWordId = wordId
          )
        case Some(id) =>
          module.innerHTML = ""
          module.appendChild(
            p(cls := "muted")("Загрузка модуля…").render
          )

          ModulesApi.loadModule(
            id,
            {
              case Some(value) =>
                module.innerHTML = ""
                moduleForm(
                  module,
                  Some(value),
                  onCancel = () =>
                    dom.window.location.href = s"/modules/$id",
                  onSave = (request, reportError) =>
                    ModulesApi.saveModule(
                      request,
                      onSaved = () =>
                        dom.window.location.href = s"/modules/$id",
                      onError = reportError
                    ),
                  focusWordId = wordId
                )
              case None =>
                module.innerHTML = ""
                module.appendChild(
                  div(cls := "empty-state")(
                    h2("Модуль не найден"),
                    a(href := "/", cls := "back-link")("← Все модули")
                  ).render
                )
            },
            message => {
              module.innerHTML = ""
              module.appendChild(
                p(cls := "error")(message).render
              )
            }
          )
      }

    openEditor(target)
  }
}
