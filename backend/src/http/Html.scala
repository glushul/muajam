package muajam.backend.http

import scalatags.Text.Frag
import zio.http.{MediaType, Response, Status}

object Html {
  def page(frag: Frag, status: Status = Status.Ok): Response =
    Response
      .text("<!doctype html>" + frag.render)
      .contentType(MediaType.text.html)
      .status(status)
}
