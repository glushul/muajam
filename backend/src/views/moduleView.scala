package muajam.backend.views

import muajam.shared.dto.{ModuleResponse, WordResponse}
import scalatags.Text.all.*

def moduleView(
    module: ModuleResponse,
    withoutHarakat: Boolean
): Frag = {
  val studyButton: Frag =
    if (module.words.isEmpty) frag()
    else
      a(
        href := s"/modules/${module.id}/study",
        cls := "btn btn-primary btn-sm"
      )("Учить")

  val wordGrid: Frag =
    if (module.words.isEmpty)
      p(cls := "muted")("В модуле пока нет слов.")
    else
      div(cls := "word-grid")(module.words.map(wordCard(_, withoutHarakat))*)

  div(cls := "module-detail")(
    a(href := "/", cls := "back-link")("← Все модули"),
    div(cls := "module-detail-header")(
      div(h2(module.name)),
      div(cls := "module-detail-meta")(
        span(cls := "badge")(wordsLabel(module.wordsCount)),
        studyButton,
        a(
          href := s"/modules/${module.id}/edit",
          cls := "btn btn-ghost btn-sm"
        )("Редактировать")
      )
    ),
    wordGrid
  )
}

def moduleNotFoundView: Frag =
  div(cls := "empty-state")(
    h2("Модуль не найден"),
    p(cls := "muted")(
      "Возможно, он был удалён или принадлежит другому пользователю."
    ),
    a(href := "/", cls := "back-link")("← Все модули")
  )

private def wordCard(
    word: WordResponse,
    withoutHarakat: Boolean
): Frag = {
  val pluralBlock: Frag =
    word.plural match {
      case Some(plural) =>
        val shownPlural =
          if (withoutHarakat)
            word.pluralWithoutHarakat.getOrElse(plural)
          else plural
        div(cls := "plural-pair")(
          div(cls := "plural-item")(
            span(cls := "plural-label")("мн. ч."),
            span(
              cls := "plural-word plural-word-highlight",
              attr("data-arabic") := plural
            )(shownPlural)
          ),
          span(cls := "plural-arrow")("←"),
          div(cls := "plural-item")(
            span(cls := "plural-label")("ед. ч."),
            span(
              cls := "plural-word",
              attr("data-arabic") := word.arabic
            )(
              if (withoutHarakat) word.withoutHarakat else word.arabic
            )
          )
        )
      case None =>
        div(cls := "plural-empty")("мн. ч. не указано")
    }

  div(cls := "word-card")(
    div(cls := "word-card-body")(
      div(
        cls := "word-arabic",
        attr("data-arabic") := word.arabic
      )(if (withoutHarakat) word.withoutHarakat else word.arabic),
      div(cls := "word-translation")(word.russian)
    ),
    pluralBlock
  )
}
