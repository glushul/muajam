package muajam.backend.views

import scalatags.Text.all.*

def grammarView: Frag =
  div(cls := "empty-state")(
    h2("Грамматика"),
    p(cls := "muted")("Раздел находится в разработке.")
  )
