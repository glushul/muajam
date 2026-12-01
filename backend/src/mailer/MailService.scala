package muajam.backend.mailer

import jakarta.mail.*
import jakarta.mail.internet.{InternetAddress, MimeMessage}
import scalatags.Text.Frag
import zio.*

import muajam.backend.Config

case class Mail(
    to: Seq[String],
    subject: String,
    body: Frag,
    from: Option[String] = None
)

trait MailService {
  def send(mail: Mail): IO[Throwable, Unit]
}

object MailService {

  val live: ZLayer[Any, Nothing, MailService] =
    ZLayer.fromZIO {
      ZIO
        .logWarning(
          "SMTP не настроен (SMTP_HOST/SMTP_FROM пусты) — отправка писем будет падать"
        )
        .when(!Config.Mail.isConfigured)
        .as(new Live)
    }

  private final class Live extends MailService {

    private val session: Session = {
      val mail = Config.Mail
      val props = java.util.Properties()
      props.put("mail.smtp.host", mail.host)
      props.put("mail.smtp.port", mail.port.toString)
      props.put("mail.smtp.auth", mail.user.nonEmpty.toString)
      props.put("mail.smtp.starttls.enable", mail.starttls.toString)
      props.put("mail.smtp.ssl.enable", mail.ssl.toString)
      props.put("mail.smtp.connectiontimeout", "10000")
      props.put("mail.smtp.timeout", "10000")
      props.put("mail.smtp.writetimeout", "10000")
      Session.getInstance(props)
    }

    def send(mail: Mail): IO[Throwable, Unit] =
      ZIO.attemptBlocking {
        if (!Config.Mail.isConfigured)
          throw new IllegalStateException(
            "SMTP не настроен: задайте SMTP_HOST и SMTP_FROM"
          )

        val message = new MimeMessage(session)
        message.setFrom(
          new InternetAddress(
            mail.from.getOrElse(Config.Mail.from),
            Config.Mail.fromName,
            "UTF-8"
          )
        )
        val recipients: Array[Address] =
          mail.to.map(to => InternetAddress(to): Address).toArray
        message.setRecipients(Message.RecipientType.TO, recipients)
        message.setSubject(mail.subject, "UTF-8")
        message.setContent(
          templates.layout(mail.body).render,
          "text/html; charset=UTF-8"
        )

        if (Config.Mail.user.nonEmpty)
          Transport.send(
            message,
            Config.Mail.user,
            Config.Mail.password
          )
        else
          Transport.send(message)
      }
  }
}
