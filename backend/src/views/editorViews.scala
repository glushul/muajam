package muajam.backend.views

import scalatags.Text.all.*

def moduleEditorView(
    moduleId: Option[Int],
    wordId: Option[Int]
): Frag =
  div(
    attr("data-widget") := "module-editor",
    moduleId.fold(frag())(id => attr("data-module-id") := id.toString),
    wordId.fold(frag())(id => attr("data-word-id") := id.toString)
  )

def studyView(moduleId: Int): Frag =
  div(
    attr("data-widget") := "study",
    attr("data-module-id") := moduleId.toString
  )
