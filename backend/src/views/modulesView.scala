package muajam.backend.views

import muajam.shared.dto.ModuleResponse
import scalatags.Text.all.*

def modulesView(
    modules: Seq[ModuleResponse],
    withoutHarakat: Boolean
): Frag =
  div(cls := "modules-page")(
    div(cls := "page-header")(
      div(cls := "page-header-title")(
        h2("Мои модули"),
        span(cls := "badge")(modulesLabel(modules.length))
      ),
      a(href := "/modules/new", cls := "btn btn-primary")(
        "+ Добавить модуль"
      )
    ),
    if (modules.isEmpty)
      p(cls := "muted")("У вас пока нет ни одного модуля.")
    else
      div(cls := "module-grid")(modules.map(card(_, withoutHarakat))*)
  )

private def card(
    module: ModuleResponse,
    withoutHarakat: Boolean
): Frag =
  a(href := s"/modules/${module.id}", cls := "module-card")(
    div(cls := "module-header")(
      h2(module.name),
      span(cls := "badge")(wordsLabel(module.wordsCount))
    ),
    if (module.words.isEmpty)
      p(cls := "muted")("В модуле пока нет слов.")
    else
      ul(cls := "word-preview")(
        module.words.map { word =>
          val shown =
            if (withoutHarakat) word.withoutHarakat else word.arabic
          li(
            span(
              cls := "word-arabic",
              attr("data-arabic") := word.arabic
            )(shown),
            span(cls := "word-translation")(word.russian)
          )
        }*
      )
  )
