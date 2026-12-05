package com.spabila.mail.smtp;

/** Correo ya redactado: asunto y cuerpo en texto y en HTML. */
record RenderedEmail(String subject, String text, String html) {
}
